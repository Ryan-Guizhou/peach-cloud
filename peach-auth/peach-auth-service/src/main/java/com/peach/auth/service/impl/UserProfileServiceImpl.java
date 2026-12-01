package com.peach.auth.service.impl;

import com.peach.satoken.context.SecurityContextHolder;
import jakarta.annotation.Nullable;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Indexed;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.auth.service.support.UserSensitiveFieldSupport;
import com.peach.auth.dao.UserAvatarHistoryDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dto.UserProfileUpdateDTO;
import com.peach.auth.entity.UserAvatarHistoryDO;
import com.peach.auth.service.IUserProfileService;
import com.peach.auth.vo.AvatarHistoryVO;
import com.peach.auth.vo.UserProfileVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.response.Response;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.fileservice.openfeign.FileFeignClient;
import com.peach.fileservice.vo.FileDownloadUrlVO;
import com.peach.fileservice.vo.FileUploadVO;
import com.peach.satoken.constant.SatokenConstant;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 用户资料服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements IUserProfileService {

    /**
     * 头像文件允许的最大字节数，5MB。
     */
    private static final long MAX_AVATAR_SIZE = 5L * 1024L * 1024L;
    /**
     * 保留的历史头像数量。
     */
    private static final int MAX_AVATAR_HISTORY = 10;
    /**
     * 头像文件的业务类型。
     */
    private static final String AVATAR_BIZ_TYPE = "USER_AVATAR";
    /**
     * 头像文件的业务标签。
     */
    private static final String AVATAR_BIZ_TAG = "PROFILE_AVATAR";

    /**
     * 更新用户资料时使用的分布式锁名。
     */
    private static final String USER_PROFILE_LOCK = "USER_PROFILE";

    private final UserDao userDao;

    private final UserAvatarHistoryDao userAvatarHistoryDao;

    private final FileFeignClient fileFeignClient;

    private final ObjectMapper objectMapper;

    private final StringRedisTemplate stringRedisTemplate;

    private final DistributedLockTemplate distributedLockTemplate;

    private final PlatformTransactionManager transactionManager;

    @Override
    public UserProfileVO getCurrentProfile() {
        String userId = requireCurrentUserId();
        UserVO user = userDao.selectById(userId);
        if (user == null || !userId.equals(user.getUserId())) {
            throw new IllegalStateException("Current user does not exist");
        }

        UserSensitiveFieldSupport.decryptUserFields(user);
        List<AvatarHistoryVO> history = loadAvatarHistory(userId);

        UserProfileVO profile = new UserProfileVO();
        profile.setUserId(user.getUserId());
        profile.setUserCode(user.getUserCode());
        profile.setUserName(user.getUserName());
        profile.setMobilePhone(user.getMobilePhone());
        profile.setEmail(user.getEmail());
        profile.setStatus(user.getStatus());
        profile.setLastestLogin(user.getLastestLogin());
        profile.setDefaultOrgId(user.getDefaultOrgId());
        profile.setAvatarHistory(history);
        profile.setCurrentAvatar(findCurrent(history));
        return profile;
    }

    @Override
    public UserProfileVO updateCurrentProfile(UserProfileUpdateDTO updateDTO) {
        String userId = requireCurrentUserId();
        return inProfileTransaction(userId, () -> {
            String userName = normalizeRequired(updateDTO.getUserName(), "User name must not be blank");
            String mobilePhone = SensitiveFieldCipher.encrypt(normalizeOptional(updateDTO.getMobilePhone()));
            String email = SensitiveFieldCipher.encrypt(normalizeOptional(updateDTO.getEmail()));
            int affected = userDao.updateProfileBasic(userId, userName, mobilePhone, email, DateUtil.nowTime(), userId);
            if (affected != 1) {
                throw new IllegalStateException("Profile update failed");
            }
            afterCommit(() -> refreshProfileName(userId, userName));
            return getCurrentProfile();
        });
    }

    @Override
    public AvatarHistoryVO uploadAvatar(MultipartFile file) {
        String userId = requireCurrentUserId();
        validateAvatar(file);
        return inProfileTransaction(userId, () -> {
            FileUploadVO uploaded = requireData(fileFeignClient.upload(file, AVATAR_BIZ_TYPE, userId,
                    AVATAR_BIZ_TAG, file.getOriginalFilename(), file.getContentType(), "用户头像", null),
                    FileUploadVO.class, "Avatar upload failed");
            if (StringUtil.isBlank(uploaded.getFileId())) {
                throw new IllegalStateException("Avatar upload result is missing a file id");
            }

            cleanupUploadOnRollback(uploaded.getFileId());
            List<AvatarHistoryVO> existing = userAvatarHistoryDao.selectActiveByUserId(userId);
            String now = DateUtil.nowTime();
            for (int index = 0; index < existing.size(); index++) {
                AvatarHistoryVO item = existing.get(index);
                int affected = userAvatarHistoryDao.updateOrder(item.getAvatarHistoryId(), userId,
                        index + 2, 0, now, userId);
                if (affected != 1) {
                    throw new IllegalStateException("Avatar history changed");
                }
            }

            UserAvatarHistoryDO historyDO = new UserAvatarHistoryDO();
            historyDO.setAvatarHistoryId(UniqueIdFacade.generateUuid());
            historyDO.setUserId(userId);
            historyDO.setFileId(uploaded.getFileId());
            historyDO.setSortNo(1);
            historyDO.setIsCurrent(1);
            historyDO.setIsDelete(0);
            historyDO.fillCreateTime(userId);
            userAvatarHistoryDao.insert(historyDO);

            if (existing.size() >= MAX_AVATAR_HISTORY) {
                List<AvatarHistoryVO> overflow = existing.subList(MAX_AVATAR_HISTORY - 1, existing.size());
                markOverflowDeleted(userId, overflow, now);
            }

            return requireCurrent(loadAvatarHistory(userId));
        });
    }

    @Override
    public AvatarHistoryVO selectAvatar(String avatarHistoryId) {
        String userId = requireCurrentUserId();
        if (StringUtil.isBlank(avatarHistoryId)) {
            throw new IllegalArgumentException("Avatar history id must not be blank");
        }
        return inProfileTransaction(userId, () -> {
            List<AvatarHistoryVO> history = userAvatarHistoryDao.selectActiveByUserId(userId);
            AvatarHistoryVO selected = null;
            for (AvatarHistoryVO item : history) {
                if (avatarHistoryId.equals(item.getAvatarHistoryId())) {
                    selected = item;
                    break;
                }
            }
            if (selected == null) {
                throw new IllegalArgumentException("Avatar history does not exist or does not belong to the current user");
            }

            List<AvatarHistoryVO> reordered = new ArrayList<>();
            reordered.add(selected);
            for (AvatarHistoryVO item : history) {
                if (!avatarHistoryId.equals(item.getAvatarHistoryId())) {
                    reordered.add(item);
                }
            }
            String now = DateUtil.nowTime();
            for (int index = 0; index < reordered.size(); index++) {
                AvatarHistoryVO item = reordered.get(index);
                int affected = userAvatarHistoryDao.updateOrder(item.getAvatarHistoryId(), userId, index + 1,
                        index == 0 ? 1 : 0, now, userId);
                if (affected != 1) {
                    throw new IllegalStateException("Avatar history changed");
                }
            }
            return requireCurrent(loadAvatarHistory(userId));
        });
    }

    /**
     * 拒绝缺少可信身份的个人资料请求，避免空标识退化为无条件查询。
     * @return 已认证用户的业务ID
     */
    private String requireCurrentUserId() {
        String userId = SecurityContextHolder.currentUserId();
        if (StringUtil.isBlank(userId)) {
            throw new IllegalStateException("Login context is missing");
        }

        return userId;
    }

    /**
     * 在全局用户锁内开启并结束独立数据库事务，直到提交或回滚及同步回调完成才释放锁。
     * @param userId 已认证用户业务ID
     * @param action 本地资料或头像变更
     * @param <T> 业务结果类型
     * @return 提交成功后的业务结果
     */
    private <T> T inProfileTransaction(String userId, Supplier<T> action) {
        return distributedLockTemplate.call(USER_PROFILE_LOCK, userId, () -> {
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
            return transaction.execute(status -> action.get());
        });
    }

    /**
     * 仅在事务确认提交后执行缓存刷新或旧文件清理。
     * @param action 提交后的操作
     */
    private void afterCommit(Runnable action) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    /**
     * 确认本地事务回滚后补偿本次新上传文件；提交结果未知时保留文件等待核查。
     * @param fileId 本次新文件业务ID
     */
    private void cleanupUploadOnRollback(String fileId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    safeDeleteFile(fileId);
                } else if (status == STATUS_UNKNOWN) {
                    log.warn("Avatar transaction outcome is unknown, fileId={}", fileId);
                }
            }
        });
    }

    /**
     * 提交后更新全局资料缓存，缓存不可用时不将已提交的数据库操作误报为回滚。
     * @param userId 已认证用户业务ID
     * @param userName 已提交的用户名称
     */
    private void refreshProfileName(String userId, String userName) {
        try {
            putProfileCacheField(userId, SatokenConstant.USER_PROFILE_FIELD_USER_NAME, userName);
        } catch (RuntimeException exception) {
            log.warn("Profile cache refresh failed, userId={}, errorType={}",
                    userId, exception.getClass().getSimpleName());
        }
    }

    /**
     * 校验头像大小、内容类型和文件头；不接受伪装成图片的内容。
     * @param file 待上传图片
     */
    private void validateAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose an avatar image");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new IllegalArgumentException("Avatar file must not exceed 5MB");
        }
        String contentType = file.getContentType();
        boolean jpeg = "image/jpeg".equalsIgnoreCase(contentType);
        boolean png = "image/png".equalsIgnoreCase(contentType);
        if (!jpeg && !png) {
            throw new IllegalArgumentException("Avatar must be a JPG or PNG file");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = new byte[8];
            int length = input.read(header);
            boolean jpegHeader = length >= 3 && (header[0] & 0xff) == 0xff
                    && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff;
            boolean pngHeader = length == 8 && (header[0] & 0xff) == 0x89
                    && header[1] == 0x50 && header[2] == 0x4e && header[3] == 0x47
                    && header[4] == 0x0d && header[5] == 0x0a && header[6] == 0x1a && header[7] == 0x0a;
            if ((jpeg && !jpegHeader) || (png && !pngHeader)) {
                throw new IllegalArgumentException("Avatar content does not match the image format");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Cannot read the avatar file", exception);
        }
    }

    /**
     * 读取当前用户的有效头像历史并逐条生成临时访问地址。
     * @param userId 已认证用户业务ID
     * @return 有效头像历史
     */
    private List<AvatarHistoryVO> loadAvatarHistory(String userId) {
        List<AvatarHistoryVO> history = userAvatarHistoryDao.selectActiveByUserId(userId);
        if (CollectionUtils.isEmpty(history)) {
            return List.of();
        }
        for (AvatarHistoryVO item : history) {
            item.setAvatarUrl(resolveAvatarUrl(item.getFileId()));
        }
        return history;
    }

    /**
     * 获取文件服务签发的临时访问地址；不可用时返回空且不输出地址。
     * @param fileId 文件业务ID
     * @return 临时访问地址或空
     */
    private String resolveAvatarUrl(String fileId) {
        try {
            FileDownloadUrlVO result = requireData(fileFeignClient.getUrl(fileId),
                    FileDownloadUrlVO.class, "Failed to get the avatar address");
            return result.getUrl();
        } catch (RuntimeException exception) {
            log.warn("Failed to resolve temporary avatar URL, fileId={}", fileId);
            return null;
        }
    }

    /**
     * 在本地事务中标记超限历史，确认提交后再清理对应远程文件。
     * @param userId 已认证用户业务ID
     * @param overflow 超限头像历史
     * @param now 当前业务时间
     */
    private void markOverflowDeleted(String userId, List<AvatarHistoryVO> overflow, String now) {
        List<String> historyIds = new ArrayList<>();
        for (AvatarHistoryVO item : overflow) {
            historyIds.add(item.getAvatarHistoryId());
        }
        if (userAvatarHistoryDao.markDeleted(historyIds, userId, now, userId) != historyIds.size()) {
            throw new IllegalStateException("Avatar history changed");
        }

        List<String> fileIds = overflow.stream().map(AvatarHistoryVO::getFileId).distinct().toList();
        afterCommit(() -> fileIds.forEach(this::safeDeleteFile));
    }

    /**
     * 尝试清理指定文件，失败仅记录业务标识以便后续核查。
     * @param fileId 文件业务ID
     */
    private void safeDeleteFile(String fileId) {
        try {
            Response response = fileFeignClient.delete(fileId);
            if (response == null || !response.isSuccess()) {
                log.warn("Avatar file cleanup was not successful, fileId={}", fileId);
            }
        } catch (RuntimeException exception) {
            log.warn("Avatar file cleanup failed, fileId={}", fileId);
        }
    }

    /**
     * 清理必填字段两端空白；空值抛出参数异常。
     * @param value 请求字段
     * @param message 参数异常提示
     * @return 清理后的非空内容
     */
    private String normalizeRequired(String value, String message) {
        String normalized = normalizeOptional(value);
        if (StringUtil.isBlank(normalized)) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }

    private String normalizeOptional(String value) {
        return StringUtil.trim(value);
    }

    /**
     * 查找当前有效头像。
     * @param history 有效历史
     * @return 当前头像或空
     */
    private AvatarHistoryVO findCurrent(List<AvatarHistoryVO> history) {
        for (AvatarHistoryVO item : history) {
            if (Integer.valueOf(1).equals(item.getIsCurrent())) {
                return item;
            }
        }
        return null;
    }

    /**
     * 要求变更后存在当前头像，否则回滚本次事务。
     * @param history 有效历史
     * @return 当前头像
     */
    private AvatarHistoryVO requireCurrent(List<AvatarHistoryVO> history) {
        AvatarHistoryVO current = findCurrent(history);
        if (current == null) {
            throw new IllegalStateException("Current avatar status update failed");
        }
        return current;
    }

    /**
     * 校验远程响应成功且存在业务数据，否则抛出异常。
     * @param response 远程响应
     * @param type 业务数据类型
     * @param message 失败提示
     * @param <T> 业务数据泛型
     * @return 转换后的业务数据
     */
    private <T> T requireData(Response response, Class<T> type, String message) {
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new IllegalStateException(message);
        }
        return objectMapper.convertValue(response.getData(), type);
    }

    /**
     * 写入指定全局资料缓存字段，空值不写入Redis。
     * @param userId 用户业务ID
     * @param field 资料字段
     * @param value 非空资料值
     */
    private void putProfileCacheField(String userId, String field, @Nullable String value) {
        if (value != null) {
            stringRedisTemplate.opsForHash().put(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId, field, value);
        }
    }
}
