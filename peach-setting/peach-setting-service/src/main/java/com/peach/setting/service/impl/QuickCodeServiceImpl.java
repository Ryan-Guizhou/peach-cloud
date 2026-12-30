package com.peach.setting.service.impl;

import com.peach.setting.common.constant.BrandOptionCodes;
import com.peach.setting.common.constant.LoginOptionCodes;
import com.peach.setting.common.constant.SettingConst;
import com.github.pagehelper.PageInfo;
import com.github.pagehelper.page.PageMethod;
import com.peach.common.PageResult;
import com.peach.common.audit.AuditContext;
import com.peach.common.constant.CaptchaTypeEnum;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.redission.repeat.annoation.RepeatLimit;
import com.peach.setting.dao.QuickCodeDao;
import com.peach.setting.dto.BrandPolicyDTO;
import com.peach.setting.dto.LoginPolicyDTO;
import com.peach.setting.dto.QuickCodeDTO;
import com.peach.setting.entity.QuickCodeDO;
import com.peach.setting.qo.QuickCodeQO;
import com.peach.setting.service.IQuickCodeService;
import com.peach.setting.service.support.PlatformSettings;
import com.peach.setting.service.support.SettingCatalog;
import com.peach.setting.vo.QuickCodeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 校验业务参数定义，并在事务提交后发布新版本。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:33
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class QuickCodeServiceImpl implements IQuickCodeService {
    /**
     * 公开登录验证码开关编码。
     */
    private static final String ENABLED = LoginOptionCodes.CAPTCHA_ENABLED;
    /**
     * 公开登录验证码类型编码。
     */
    private static final String TYPE = LoginOptionCodes.CAPTCHA_TYPE;

    private final QuickCodeDao dao;

    private final SettingCatalog cache;

    /**
     * 校验当前登录用户在凭证机构内具备系统管理员身份，缺失登录上下文或身份不足时抛出业务异常。
     */
    private void requireAdministrator() {
        String userId = AuditContext.currentUserId().orElseThrow(() -> new BusinessException("Login required"));
        if (!dao.isAdministrator(userId, AuditContext.requireOrgId())) {
            throw new BusinessException("Platform administrator required");
        }
    }

    @Override
    public Map<String, String> publicLoginOptions() {
        Map<String, String> values = new LinkedHashMap<>();
        for (QuickCodeVO option : dao.selectPublicOptions(LoginOptionCodes.ALL)) {
            String value = option.getValue() == null ? option.getDefaultValue() : option.getValue();
            values.put(option.getCode(), value);
        }
        // 逐项校验而不是比对固定数量，新增登录参数不会让整页失效。
        if (!values.keySet().containsAll(LoginOptionCodes.ALL)
                || !Set.of("true", "false").contains(String.valueOf(values.get(ENABLED)))
                || !CaptchaTypeEnum.supports(String.valueOf(values.get(TYPE)))) {
            throw new BusinessException("Invalid login settings");
        }
        return values;
    }

    @Override
    public LoginPolicyDTO loginPolicy() {
        requireAdministrator();
        var options = publicLoginOptions();
        return new LoginPolicyDTO(Boolean.valueOf(options.get(ENABLED)), options.get(TYPE));
    }

    @Override
    public BrandPolicyDTO brandPolicy() {
        requireAdministrator();
        Map<String, String> values = new LinkedHashMap<>();
        BrandOptionCodes.ALL.forEach(code -> values.put(code, ""));
        for (QuickCodeVO option : dao.selectPublicOptions(BrandOptionCodes.ALL)) {
            if (option != null && option.getCode() != null) {
                String value = option.getValue() == null ? option.getDefaultValue() : option.getValue();
                values.put(option.getCode(), value == null ? "" : value);
            }
        }
        return new BrandPolicyDTO(
                values.get(BrandOptionCodes.LOGO_URL),
                values.get(BrandOptionCodes.LOGO_DARK_URL),
                values.get(BrandOptionCodes.FAVICON_URL),
                values.get(BrandOptionCodes.COPYRIGHT_TEXT),
                values.get(BrandOptionCodes.ICP_LICENSE));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateBrandPolicy(BrandPolicyDTO policy) {
        requireAdministrator();
        var rows = dao.lockOptions(BrandOptionCodes.ALL);
        if (rows.size() != BrandOptionCodes.ALL.size()) {
            throw new BusinessException("Brand configuration is not initialized");
        }
        Map<String, String> submitted = new LinkedHashMap<>();
        submitted.put(BrandOptionCodes.LOGO_URL, policy.logoUrl());
        submitted.put(BrandOptionCodes.LOGO_DARK_URL, policy.logoDarkUrl());
        submitted.put(BrandOptionCodes.FAVICON_URL, policy.faviconUrl());
        submitted.put(BrandOptionCodes.COPYRIGHT_TEXT, policy.copyrightText());
        submitted.put(BrandOptionCodes.ICP_LICENSE, policy.icpLicense());

        for (QuickCodeVO row : rows) {
            QuickCodeDO value = new QuickCodeDO();
            BeanUtils.copyProperties(row, value);
            String next = submitted.get(row.getCode());
            // 允许清空展示项：空字符串写入 PARAM_VALUE，不保留旧值。
            value.setValue(next == null ? "" : next);
            value.setValueType("STRING");
            value.setPublicFlag(1);
            value.setStatus(1);
            validate(value);
            value.fillModifyTime();
            // 行锁已确认记录存在；内容未变化时影响行数可能为 0，因此只在确实失败时报告。
            if (dao.updateBrandOption(value) != 1
                    && (!value.getValue().equals(row.getValue())
                    || !Integer.valueOf(1).equals(row.getStatus())
                    || !Integer.valueOf(1).equals(row.getPublicFlag()))) {
                throw new BusinessException("Brand configuration was not updated");
            }
        }
        cache.parametersChanged();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateLoginPolicy(LoginPolicyDTO policy) {
        requireAdministrator();
        var rows = dao.lockOptions(LoginOptionCodes.POLICY_MANAGED);
        if (rows.size() != LoginOptionCodes.POLICY_MANAGED.size() || policy.enabled() == null
                || !CaptchaTypeEnum.supports(String.valueOf(policy.type()))) {
            throw new BusinessException("Invalid login captcha policy");
        }
        for (QuickCodeVO row : rows) {
            QuickCodeDO value = new QuickCodeDO();
            BeanUtils.copyProperties(row, value);
            boolean enabled = ENABLED.equals(row.getCode());
            value.setValueType(enabled ? "BOOLEAN" : "STRING");
            value.setValue(enabled ? policy.enabled().toString() : policy.type());
            value.setPublicFlag(1);
            value.setStatus(1);
            validate(value);
            value.fillModifyTime();
            if (dao.updateLoginOption(value) != 1 && (!value.getValue().equals(row.getValue())
                    || !value.getValueType().equals(row.getValueType())
                    || !Integer.valueOf(1).equals(row.getStatus()) || !Integer.valueOf(1).equals(row.getPublicFlag()))) {
                throw new BusinessException("Login policy was not updated");
            }
        }
        cache.parametersChanged();
    }

    @Override
    public PageResult<QuickCodeVO> pageList(QuickCodeQO query) {
        PlatformSettings.requireActor();
        PlatformSettings.requirePage(query);
        PageInfo<QuickCodeVO> page = PageMethod.startPage(query.getPageNum(), query.getPageSize())
                .doSelectPageInfo(() -> dao.selectByQO(query));
        return new PageResult<>(page.getList(), page.getTotal());
    }

    @Override
    public QuickCodeVO selectById(String id) {
        PlatformSettings.requireActor();
        QuickCodeVO value = cache.read("quickCodeDao", id, QuickCodeVO.class, () -> dao.selectById(id));
        if (value == null) {
            throw new BusinessException("Parameter was not found");
        }
        requireGenericParameter(value.getCode());
        return value;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    @RepeatLimit(name = "parameter", keys = {"#p0?.code"},
            scoped = true, durationTime = RepeatLimit.INTERACTIVE_SECONDS)
    public void add(QuickCodeDTO command) {
        PlatformSettings.requireActor();
        requireGenericParameter(command.getCode());
        QuickCodeDO value = new QuickCodeDO();
        BeanUtils.copyProperties(command, value);
        value.setId(UniqueIdFacade.generateUuid());
        value.setIsDelete(0);
        value.setStatus(value.getStatus() == null ? 1 : value.getStatus());
        value.setPublicFlag(value.getPublicFlag() == null ? 0 : value.getPublicFlag());
        applyClears(command, value);
        validate(value);
        value.fillCreateTime();
        try {
            dao.insert(value);
        } catch (DuplicateKeyException exception) {
            throw new BusinessException("Parameter code already exists");
        }
        cache.parametersChanged();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void update(QuickCodeDTO command) {
        PlatformSettings.requireActor();
        QuickCodeDO value = dao.lockById(command.getId());
        if (value == null) {
            throw new BusinessException("Parameter was not found");
        }
        requireGenericParameter(value.getCode());
        String code = value.getCode();
        if (command.getName() != null) {
            value.setName(command.getName());
        }
        if (command.getModuleCode() != null) {
            value.setModuleCode(command.getModuleCode());
        }
        if (command.getValueType() != null) {
            value.setValueType(command.getValueType());
        }
        if (command.getValue() != null) {
            value.setValue(command.getValue());
        }
        if (command.getDefaultValue() != null) {
            value.setDefaultValue(command.getDefaultValue());
        }
        if (command.getMinValue() != null) {
            value.setMinValue(command.getMinValue());
        }
        if (command.getMaxValue() != null) {
            value.setMaxValue(command.getMaxValue());
        }
        if (command.getPublicFlag() != null) {
            value.setPublicFlag(command.getPublicFlag());
        }
        if (command.getStatus() != null) {
            value.setStatus(command.getStatus());
        }
        value.setCode(code);
        applyClears(command, value);
        validate(value);
        value.fillModifyTime();
        // 行锁已确认记录存在；重复保存可能没有物理变更，不能按影响行数误报失败。
        dao.updateDefinition(value);
        cache.parametersChanged();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void delById(String id) {
        QuickCodeVO value = selectById(id);
        if (value.getCode().startsWith("AUTH_LOGIN.") || value.getCode().startsWith("GATEWAY_")) {
            throw new BusinessException("Built-in parameter cannot be deleted");
        }
        dao.delById(id);
        cache.parametersChanged();
    }

    @Override
    public String resolve(String code, boolean publicOnly) {
        QuickCodeVO value = cache.read("quickCode", code, QuickCodeVO.class, () -> dao.selectByCode(code));
        if (value == null || !Integer.valueOf(1).equals(value.getStatus())
                || (publicOnly && !Integer.valueOf(1).equals(value.getPublicFlag()))) {
            throw new BusinessException("Parameter is unavailable");
        }
        return value.getValue() == null ? value.getDefaultValue() : value.getValue();
    }

    /**
     * 专用网关策略只能通过白名单管理入口修改，不能借通用参数权限越权。
     *
     * @param code 参数稳定编码
     */
    private void requireGenericParameter(String code) {
        if (code != null && LoginOptionCodes.POLICY_MANAGED.contains(code)) {
            throw new BusinessException("Use the login policy endpoint");
        }
        if (code != null && BrandOptionCodes.ALL.contains(code)) {
            throw new BusinessException("Use the brand policy endpoint");
        }
        if (code == null || code.startsWith("GATEWAY_")) {
            throw new BusinessException("Gateway parameters require the dedicated policy endpoint");
        }
    }

    /**
     * 显式清空与非空赋值不能同时出现，不支持的字段拒绝写入。
     *
     * @param command 本次命令
     * @param value 合并后的参数定义
     */
    private void applyClears(QuickCodeDTO command, QuickCodeDO value) {
        if (command.getClearFields() == null) {
            return;
        }
        for (String field : command.getClearFields()) {
            if (field == null) {
                throw new BusinessException("Unsupported field to clear");
            }
            switch (field) {
                case "value" -> {
                    if (command.getValue() != null) {
                        throw new BusinessException("Conflicting value update");
                    }
                    value.setValue(null);
                }
                case "defaultValue" -> {
                    if (command.getDefaultValue() != null) {
                        throw new BusinessException("Conflicting default value update");
                    }
                    value.setDefaultValue(null);
                }
                case "minValue" -> {
                    if (command.getMinValue() != null) {
                        throw new BusinessException("Conflicting minimum update");
                    }
                    value.setMinValue(null);
                }
                case "maxValue" -> {
                    if (command.getMaxValue() != null) {
                        throw new BusinessException("Conflicting maximum update");
                    }
                    value.setMaxValue(null);
                }
                default -> throw new BusinessException("Unsupported field to clear");
            }
        }
    }

    /**
     * 校验合并后的类型、状态和边界；不接受缺少有效值的布尔或数值参数。
     *
     * @param value 完整参数定义
     */
    private void validate(QuickCodeDO value) {
        if (value.getName() == null || value.getName().isBlank()
                || value.getValueType() == null || !Set.of("STRING", "BOOLEAN", "NUMBER").contains(value.getValueType())
                || value.getStatus() == null || !Set.of(0, 1).contains(value.getStatus())
                || value.getPublicFlag() == null || !Set.of(0, 1).contains(value.getPublicFlag())) {
            throw new BusinessException("Invalid parameter definition");
        }
        validateValue(value, value.getValue());
        validateValue(value, value.getDefaultValue());
        String effective = value.getValue() == null ? value.getDefaultValue() : value.getValue();
        if (!"STRING".equals(value.getValueType()) && effective == null) {
            throw new BusinessException("An effective parameter value is required");
        }
        if ("AUTH_LOGIN.ENCRYPTION_ALGORITHM".equals(value.getCode()) && !"RSA-OAEP".equals(effective)) {
            throw new BusinessException("Unsupported login encryption algorithm");
        }
        if (SettingConst.IP_WHITELIST_ENABLED_CODE.equals(value.getCode())
                && (!"BOOLEAN".equals(value.getValueType()) || !Integer.valueOf(1).equals(value.getStatus()))) {
            throw new BusinessException("IP policy must remain an enabled boolean parameter");
        }
        if (value.getMinValue() != null && value.getMaxValue() != null
                && value.getMinValue().compareTo(value.getMaxValue()) > 0) {
            throw new BusinessException("Minimum must not exceed maximum");
        }
    }

    /**
     * 非空值须满足类型与数值范围，不把空字符串隐式转换为默认值。
     *
     * @param definition 参数定义
     * @param text 待校验的当前值或默认值
     */
    private void validateValue(QuickCodeDO definition, String text) {
        if (text == null) {
            return;
        }
        if ("BOOLEAN".equals(definition.getValueType()) && !"true".equals(text) && !"false".equals(text)) {
            throw new BusinessException("Boolean parameter must be true or false");
        }
        if ("NUMBER".equals(definition.getValueType())) {
            try {
                BigDecimal number = new BigDecimal(text);
                if ((definition.getMinValue() != null && number.compareTo(definition.getMinValue()) < 0)
                        || (definition.getMaxValue() != null && number.compareTo(definition.getMaxValue()) > 0)) {
                    throw new BusinessException("Parameter is outside the allowed range");
                }
            } catch (NumberFormatException exception) {
                throw new BusinessException("Invalid numeric parameter");
            }
        }
    }
}
