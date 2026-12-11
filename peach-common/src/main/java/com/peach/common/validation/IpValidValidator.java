package com.peach.common.validation;

import com.google.common.net.InetAddresses;
import com.peach.common.annoation.IpValid;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * 判断字符串是不是 IP 字面量。使用地址解析而不是域名查询。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/11 11:18
 */
public class IpValidValidator implements ConstraintValidator<IpValid, CharSequence> {

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return InetAddresses.isInetAddress(value.toString());
    }
}
