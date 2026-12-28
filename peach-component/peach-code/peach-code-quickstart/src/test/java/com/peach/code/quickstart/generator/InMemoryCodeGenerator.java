package com.peach.code.quickstart.generator;

import com.peach.code.CodeGenerator;
import com.peach.code.CodeGeneratorException;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * 内存版 {@link CodeGenerator}：在无 MySQL/Redis 时复现公开契约——按类型隔离、顺序递增、
 * 规则默认前缀补零格式，以及类型字符校验。
 *
 * 不替代默认 {@code PeachCodeGenerator}；生产必须使用 MySQL 单一发号权威的自动配置实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 17:55
 */
public class InMemoryCodeGenerator implements CodeGenerator {

    /**
     * 编码分段的合法字符范围。
     */
    private static final Pattern SAFE_PART = Pattern.compile("[A-Za-z0-9][A-Za-z0-9-]{0,31}");

    /**
     * 流水号默认补齐位数。
     */
    private static final int DEFAULT_WIDTH = 5;

    private final Map<String, AtomicLong> sequences = new ConcurrentHashMap<>();

    @Override
    public String next(String codeType) {
        validatePart(codeType, "codeType");
        String type = codeType.toUpperCase(Locale.ROOT);
        String prefix = switch (type) {
            case "MENU" -> "M";
            case "ROLE" -> "R";
            case "RESOURCE" -> "RES";
            case "FUNCTION" -> "F";
            default -> throw new CodeGeneratorException("Unknown codeType in quickstart");
        };
        long value = sequences.computeIfAbsent(type, ignored -> new AtomicLong(0)).incrementAndGet();
        if (value > 99999) {
            throw new CodeGeneratorException("Code sequence exceeds MAX_CODE_WIDTH");
        }
        return format(prefix, value, DEFAULT_WIDTH);
    }

    /**
     * 清空全部内存序号，供测试隔离。
     */
    public void reset() {
        sequences.clear();
    }

    /**
     * 按示例规则拼接业务编码。
     *
     * @param prefix 名称前缀
     * @param value 待处理的值
     * @param width 编码位宽
     * @return 按规则组合的编码
     */
    private static String format(String prefix, long value, int width) {
        String number = Long.toString(value);
        StringBuilder result = new StringBuilder(width);
        for (int i = number.length(); i < width; i++) {
            result.append('0');
        }
        result.append(number);
        return prefix + result;
    }

    /**
     * 排除非法编码片段。
     *
     * @param value 待处理的值
     * @param name 配置名称
     */
    private static void validatePart(String value, String name) {
        if (value == null || !SAFE_PART.matcher(value).matches()) {
            throw new CodeGeneratorException(name + " contains unsupported characters");
        }
    }
}
