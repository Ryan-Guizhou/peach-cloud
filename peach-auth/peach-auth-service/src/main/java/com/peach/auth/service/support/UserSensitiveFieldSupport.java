package com.peach.auth.service.support;

import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.auth.entity.UserDO;
import com.peach.auth.vo.UserVO;
import com.peach.common.util.desensitize.DesensitizeUtil;

/**
 * 用户敏感字段加解密与展示脱敏辅助。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/1 20:02
 */
public final class UserSensitiveFieldSupport {

    private UserSensitiveFieldSupport() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * 对用户敏感字段执行存储前加密。
     *
     * @param user 用户信息
     */
    public static void encryptUserFields(UserDO user) {
        if (user == null) {
            return;
        }
        user.setMobilePhone(SensitiveFieldCipher.encrypt(user.getMobilePhone()));
        user.setEmail(SensitiveFieldCipher.encrypt(user.getEmail()));
        user.setIdentityCode(SensitiveFieldCipher.encrypt(user.getIdentityCode()));
    }

    /**
     * 还原用户信息中的加密字段。
     *
     * @param user 用户信息
     */
    public static void decryptUserFields(UserVO user) {
        if (user == null) {
            return;
        }
        user.setMobilePhone(SensitiveFieldCipher.decrypt(user.getMobilePhone()));
        user.setEmail(SensitiveFieldCipher.decrypt(user.getEmail()));
        user.setIdentityCode(SensitiveFieldCipher.decrypt(user.getIdentityCode()));
    }

    /**
     * 对展示字段脱敏，调用前需确保字段已解密。
     */
    public static void maskUserFields(UserVO user) {
        if (user == null) {
            return;
        }
        user.setMobilePhone(DesensitizeUtil.maskMobile(user.getMobilePhone()));
        user.setEmail(DesensitizeUtil.maskEmail(user.getEmail()));
        user.setIdentityCode(DesensitizeUtil.maskIdCard(user.getIdentityCode()));
    }

    /**
     * 解密后按展示规则脱敏。
     */
    public static void decryptAndMaskUserFields(UserVO user) {
        decryptUserFields(user);
        maskUserFields(user);
    }
}
