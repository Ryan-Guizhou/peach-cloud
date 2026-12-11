package com.peach.common.validation;

import com.peach.common.annoation.DateTimeValid;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * 按严格日历解析字符串日期或日期时间。缺位数字和溢出的月日时分秒都不通过。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/11 11:18
 */
public class DateTimeValidValidator implements ConstraintValidator<DateTimeValid, CharSequence> {

    /**
     * 严格日期格式。uuuu 是四位年份，避免 yyyy 在严格模式下要求纪元。
     */
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    /**
     * 严格日期时间格式，精确到秒。
     */
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);

    private DateTimeValid.Style style = DateTimeValid.Style.EITHER;

    @Override
    public void initialize(DateTimeValid constraintAnnotation) {
        this.style = constraintAnnotation.style();
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        String text = value.toString();
        return switch (style) {
            case DATE -> isDate(text);
            case DATE_TIME -> isDateTime(text);
            case EITHER -> isDate(text) || isDateTime(text);
        };
    }

    /**
     * 判断文本是否为真实存在的日期。
     *
     * @param text 原始字符串
     * @return 能按 yyyy-MM-dd 严格解析时返回 true
     */
    private static boolean isDate(String text) {
        try {
            LocalDate.parse(text, DATE_FORMATTER);
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }

    /**
     * 判断文本是否为真实存在的日期时间。
     *
     * @param text 原始字符串
     * @return 能按 yyyy-MM-dd HH:mm:ss 严格解析时返回 true
     */
    private static boolean isDateTime(String text) {
        try {
            LocalDateTime.parse(text, DATE_TIME_FORMATTER);
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }
}
