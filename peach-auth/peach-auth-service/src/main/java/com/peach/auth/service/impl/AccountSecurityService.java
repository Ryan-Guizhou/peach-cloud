package com.peach.auth.service.impl;

import com.peach.auth.service.support.SecurityAuditService;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.common.PasswordCredentialSupport;
import com.peach.auth.common.RsaPasswordUtil;
import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dto.AccountChallengeDTO;
import com.peach.auth.dto.AccountVerificationDTO;
import com.peach.auth.service.LoginLockService;
import com.peach.auth.service.support.AccountChallengeDelivery;
import com.peach.auth.service.support.IdentityContactSupport;
import com.peach.auth.service.support.LoginInitConfigSupport;
import com.peach.auth.service.support.LoginPermissionCacheRefresher;
import com.peach.auth.service.support.LoginTicketService;
import com.peach.auth.vo.AccountChallengeVO;
import com.peach.auth.vo.AccountSecurityVO;
import com.peach.captcha.model.CaptchaVO;
import com.peach.captcha.service.CaptchaService;
import com.peach.common.exception.BusinessException;
import com.peach.common.constant.SaTokenConstant;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import com.peach.satoken.context.SecurityContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 本人身份激活、找回与经验证联系方式维护，所有验证码原子一次性消费并绑定账号版本。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Indexed
@Service
@Slf4j
@RequiredArgsConstructor
public class AccountSecurityService {
    /** 用于生成独立安全随机数的随机源。 */
    private static final SecureRandom RANDOM = new SecureRandom();
    /** 账号身份挑战 Redis 键前缀。 */
    private static final String PREFIX = "peach:auth:identity-challenge:";
    /** 原子核对并消费一次性挑战、限制失败尝试的 Redis 脚本。 */
    private static final DefaultRedisScript<String> CONSUME = new DefaultRedisScript<>("""
            local value = redis.call('GET', KEYS[1])
            if not value then return nil end
            local row = cjson.decode(value)
            if row.purpose ~= ARGV[1] then return nil end
            row.attempts = row.attempts + 1
            if row.digest ~= ARGV[2] then
                local ttl = redis.call('TTL', KEYS[1])
                if row.attempts >= 5 or ttl <= 0 then redis.call('DEL', KEYS[1])
                else redis.call('SETEX', KEYS[1], ttl, cjson.encode(row)) end
                return nil
            end
            redis.call('DEL', KEYS[1])
            return value
            """, String.class);

    private final UserDao userDao;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final IdentityContactSupport contacts;
    private final AccountChallengeDelivery delivery;
    private final DistributedLockTemplate locks;
    private final LoginPermissionCacheRefresher versions;
    private final PlatformTransactionManager transactionManager;
    private final LoginInitConfigSupport loginConfig;
    private final CaptchaService captchaService;

    private final LoginLockService loginLocks;

    private final SecurityAuditService audit;

    /** 创建待激活身份；已有身份只能由本人认证接受，不覆盖原账号或联系方式。 */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public String reserveInvitedAccount(String userCode, String email, String actorId, String now) {
        ThrowUtil.throwIf(userCode == null || !userCode.matches("[A-Za-z0-9_.-]{3,32}"),
                () -> new BusinessException("Invalid invited account code"));
        AccountSecurityVO existing = userDao.selectSecurityAccount(userCode);
        if (existing != null) {
            ThrowUtil.throwIf(!Set.of("PENDING", "ENABLE", "1").contains(existing.getStatus()),
                    () -> new BusinessException("Invited account is unavailable"));
            return existing.getUserId();
        }
        String normalized = contacts.normalize("EMAIL", email);
        String userId = UniqueIdFacade.generateUuid();
        ThrowUtil.throwIf(userDao.insertInvitedAccount(userId, userCode, SensitiveFieldCipher.encrypt(normalized),
                        actorId, now) != 1,
                () -> new BusinessException("Unable to reserve invited account"));
        return userId;
    }

    /** 显式类型精确登录定位；未验证、未启用、无效标识都不作为账号回退。 */
    public String resolveLoginCode(String type, String value) {
        if (type == null || "USER_CODE".equals(type)) {
            return value == null ? null : value.trim();
        }
        return userDao.resolveLoginCode(type, contacts.loginHash(type, value));
    }

    /** 发起验证；匿名恢复和激活统一返回不带账号存在性的挑战结构。 */
    public AccountChallengeVO challenge(AccountChallengeDTO input) {
        String purpose = input.getPurpose();
        ThrowUtil.throwIf(!Set.of("ACTIVATE", "RECOVER", "CONTACT").contains(Objects.toString(purpose, "")),
                () -> new BusinessException("Invalid verification purpose"));
        verifyCaptcha(input);
        String code = String.format(java.util.Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        byte[] entropy = new byte[32];
        RANDOM.nextBytes(entropy);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(entropy);
        String username = "CONTACT".equals(purpose) ? null : resolveLoginCode(input.getLoginType(), input.getUsername());
        AccountSecurityVO account;
        String type;
        String target;
        if ("CONTACT".equals(purpose)) {
            String userId = currentUser();
            throttle("credentials:" + userId);
            account = new TransactionTemplate(transactionManager).execute(status -> userDao.lockSecurityAccount(userId));
            ThrowUtil.throwIf(account == null || !Objects.equals(account.getAuthVersion(), currentSessionVersion())
                            || !PasswordCredentialSupport.matches(decryptPassword(input.getPassword()), account.getPassword(), false),
                    () -> new BusinessException("Current credentials are invalid"));
            type = input.getLoginType();
            target = contacts.normalize(type, input.getContact());
        } else {
            account = StringUtil.isBlank(username) ? null : userDao.selectSecurityAccount(username);
            type = "EMAIL";
            target = account == null ? null : SensitiveFieldCipher.decrypt(account.getEmail());
            if (account == null || target == null || account.getAuthVersion() == null
                    || ("ACTIVATE".equals(purpose) && !"PENDING".equals(account.getStatus()))
                    || ("RECOVER".equals(purpose) && (!Set.of("ENABLE", "1").contains(account.getStatus())
                    || !Integer.valueOf(1).equals(account.getEmailVerified())))) {
                // 无账号也执行同一限流和HMAC路径，不创建可兑换凭证。
                throttle("anonymous:" + Objects.toString(username, ""));
                contacts.hmac("CODE:" + purpose + ":" + id + ":" + code);
                return new AccountChallengeVO(id, 300);
            }
        }

        throttle(account.getUserId());
        Binding binding = new Binding(account.getUserId(), account.getAuthVersion(), purpose, type,
                SensitiveFieldCipher.encrypt(target), input.isEnableLogin(),
                contacts.hmac("CODE:" + purpose + ":" + id + ":" + code), 0);
        String key = PREFIX + LoginTicketService.digest(id);
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(binding), Duration.ofMinutes(5));
            delivery.send(type, target, code, id);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("Verification is unavailable");
        } catch (RuntimeException exception) {
            redis.delete(key);
            throw exception;
        }
        return new AccountChallengeVO(id, 300);
    }

    /** 兑换一次性凭证；不签发业务会话，成功后必须重新登录。 */
    @Transactional(propagation = Propagation.NEVER)
    public void verify(String purpose, AccountVerificationDTO input) {
        ThrowUtil.throwIf(!Set.of("ACTIVATE", "RECOVER", "CONTACT").contains(purpose),
                () -> new BusinessException("Invalid verification purpose"));
        String raw = redis.execute(CONSUME, List.of(PREFIX + LoginTicketService.digest(input.getChallengeId())),
                purpose, contacts.hmac("CODE:" + purpose + ":" + input.getChallengeId() + ":" + input.getCode()));
        ThrowUtil.throwIf(raw == null, () -> new BusinessException("Verification code is invalid or expired"));
        Binding binding;
        try {
            binding = objectMapper.readValue(raw, Binding.class);
        } catch (JsonProcessingException exception) {
            throw new BusinessException("Verification is unavailable");
        }
        locks.call("AUTH_CONTEXT_SWITCH", binding.userId(), () -> {
            String userCode = new TransactionTemplate(transactionManager).execute(status -> {
                AccountSecurityVO account = userDao.lockSecurityAccount(binding.userId());
                ThrowUtil.throwIf(account == null || !Objects.equals(account.getAuthVersion(), binding.authVersion())
                                || binding.authVersion() == Long.MAX_VALUE,
                        () -> new BusinessException("Account changed, request verification again"));
                if ("CONTACT".equals(purpose)) {
                    ThrowUtil.throwIf(!binding.userId().equals(currentUser())
                                    || !Objects.equals(account.getAuthVersion(), currentSessionVersion()),
                            () -> new BusinessException("Account session changed"));
                }
                ThrowUtil.throwIf(!versions.blockUserVersion(binding.userId(), binding.authVersion())
                                && !versions.prepareUserVersionRecovery(binding.userId(), binding.authVersion()),
                        () -> new BusinessException("Authorization service is unavailable"));
                StpUtil.logout(binding.userId());
                String now = DateUtil.nowTime();
                int changed;
                if ("CONTACT".equals(purpose)) {
                    String plain = SensitiveFieldCipher.decrypt(binding.contact());
                    ThrowUtil.throwIf(plain == null, () -> new BusinessException("Verification is unavailable"));
                    String hash = binding.enableLogin() ? contacts.loginHash(binding.type(), plain) : null;
                    changed = userDao.changeVerifiedContact(binding.userId(), binding.authVersion(), binding.type(),
                            SensitiveFieldCipher.encrypt(plain), hash, binding.enableLogin(), now);
                } else {
                    String password = decryptPassword(input.getNewPassword());
                    ThrowUtil.throwIf(password.codePointCount(0, password.length()) < 12
                                    || password.getBytes(StandardCharsets.UTF_8).length > 62,
                            () -> new BusinessException("New password must contain at least 12 characters and at most 62 UTF-8 bytes"));
                    String encoded = PasswordCredentialSupport.encode(password);
                    if ("ACTIVATE".equals(purpose)) {
                        changed = userDao.activateInvitedAccount(binding.userId(), binding.authVersion(), encoded, now);
                    } else {
                        ThrowUtil.throwIf(!Set.of("ENABLE", "1").contains(account.getStatus())
                                        || !Integer.valueOf(1).equals(account.getEmailVerified()),
                                () -> new BusinessException("Account recovery is unavailable"));
                        changed = userDao.recoverCredential(binding.userId(), account.getPassword(), binding.authVersion(), encoded, now);
                    }
                }
                ThrowUtil.throwIf(changed != 1, () -> new BusinessException("Account changed, request verification again"));
                audit.recordVerifiedIdentity(binding.userId(), "ACTIVATE".equals(purpose) ? "ACCOUNT_ACTIVATE"
                        : "CONTACT".equals(purpose) ? "CONTACT_VERIFY" : "PASSWORD_RESET");
                return account.getUserCode();
            });
            // 事务已提交才发布；失败保留BLOCKED，既有认证恢复流程可推进版本后恢复。
            try {
                versions.publishUserVersion(binding.userId(), binding.authVersion() + 1);
            } catch (RuntimeException exception) {
                // 凭证已经提交，保留阻断并由下一次真实密码认证恢复，不把发布错误伪装为数据库回滚。
                log.warn("Committed identity version awaits recovery, userId={}, errorType={}",
                        binding.userId(), exception.getClass().getSimpleName());
            }
            try {
                loginLocks.clearOnSuccess(userCode);
            } catch (RuntimeException exception) {
                log.warn("Committed identity recovery could not clear login risk state, userId={}, errorType={}",
                        binding.userId(), exception.getClass().getSimpleName());
            }
            return null;
        });
    }

    /** 本人安全设置只返回掩码和验证状态，不直接返回已解密联系方式。 */
    public Map<String, Object> status() {
        String userId = currentUser();
        AccountSecurityVO account = new TransactionTemplate(transactionManager).execute(tx -> userDao.lockSecurityAccount(userId));
        ThrowUtil.throwIf(account == null, () -> new BusinessException("Account is unavailable"));
        return Map.of("emailVerified", Integer.valueOf(1).equals(account.getEmailVerified()),
                "mobileVerified", Integer.valueOf(1).equals(account.getMobileVerified()),
                "emailLoginEnabled", Integer.valueOf(1).equals(account.getEmailLoginEnabled()),
                "mobileLoginEnabled", Integer.valueOf(1).equals(account.getMobileLoginEnabled()));
    }

    /**
     * 校验当前登录配置要求的验证码，未通过时拒绝账号安全操作。
     * @param input 携带验证码的账号安全请求
     * @throws BusinessException 校验或授权条件不满足
     */
    private void verifyCaptcha(AccountChallengeDTO input) {
        if (!loginConfig.isCaptchaRequired()) {
            return;
        }
        CaptchaVO captcha = new CaptchaVO();
        captcha.setCaptchaType(loginConfig.resolveCaptchaType());
        captcha.setCaptchaVerification(input.getCaptchaVerification());
        captcha.setClientUid(input.getClientUid());
        var result = captchaService.verification(captcha);
        ThrowUtil.throwIf(result == null || !result.isSuccess(), () -> new BusinessException("Captcha verification failed"));
    }

    /**
     * 按联系方式独立索引建立一分钟的请求节流，重复请求拒绝发放新验证码。
     * @param identifier 待验证的联系方式
     * @throws BusinessException 校验或授权条件不满足
     */
    private void throttle(String identifier) {
        Boolean accepted = redis.opsForValue().setIfAbsent("peach:auth:identity-rate:" + contacts.hmac(identifier),
                "1", Duration.ofSeconds(60));
        ThrowUtil.throwIf(!Boolean.TRUE.equals(accepted), () -> new BusinessException("Wait before requesting another verification"));
    }

    /**
     * 核验可信安全上下文与当前登录账号一致，不接受无会话身份。
     * @return 已核验的账号业务ID
     */
    private String currentUser() {
        String userId = SecurityContextHolder.currentUserId();
        ThrowUtil.throwIf(StringUtil.isBlank(userId) || !userId.equals(StpUtil.getLoginIdDefaultNull()),
                () -> new BusinessException("Login required"));
        return userId;
    }

    /**
     * 读取当前 Token Session 绑定的账号授权版本，格式无效时拒绝继续。
     * @return 当前会话账号版本
     * @throws BusinessException 校验或授权条件不满足
     */
    private Long currentSessionVersion() {
        try {
            return Long.valueOf(StpUtil.getTokenSession().getString(SaTokenConstant.TOKEN_SESSION_USER_AUTH_VERSION));
        } catch (RuntimeException exception) {
            throw new BusinessException("Account session changed");
        }
    }

    /**
     * 解密账号安全请求携带的密码，拒绝空值及解密失败。
     * @param value 客户端加密密码
     * @return 解密后用于本次凭证校验的密码
     * @throws BusinessException 校验或授权条件不满足
     */
    private String decryptPassword(String value) {
        try {
            String plain = RsaPasswordUtil.decrypt(value);
            ThrowUtil.throwIf(StringUtil.isBlank(plain), () -> new BusinessException("Invalid credentials"));
            return plain;
        } catch (Exception exception) {
            throw new BusinessException("Invalid credentials");
        }
    }

    /**
     * Redis仅存储最小绑定、密文及独立HMAC，不保存验证码明文。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 20:00
     */
    private record Binding(String userId, Long authVersion, String purpose, String type, String contact,
                           boolean enableLogin, String digest, int attempts) {
    }
}
