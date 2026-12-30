package com.peach.email.enums;

/**
 * 邮件重要性等级，对应 RFC 2156 的优先级头。
 *
 * <p>多数客户端据此显示重要标记或高亮，不改变投递路径。未设置时不写入任何优先级头，
 * 由客户端按普通邮件处理。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 17:30
 */
public enum MailPriority {

    /**
     * 高优先级，客户端通常显示为重要。
     */
    HIGH("1", "High", "urgent"),

    /**
     * 普通优先级。
     */
    NORMAL("3", "Normal", "normal"),

    /**
     * 低优先级。
     */
    LOW("5", "Low", "non-urgent");

    private final String xPriority;

    private final String importance;

    private final String priority;

    /**
     * 绑定三种等价优先级头的取值。
     *
     * @param xPriority {@code X-Priority} 取值
     * @param importance {@code Importance} 取值
     * @param priority {@code Priority} 取值
     */
    MailPriority(String xPriority, String importance, String priority) {
        this.xPriority = xPriority;
        this.importance = importance;
        this.priority = priority;
    }

    /**
     * 获取 {@code X-Priority} 取值。
     *
     * @return 1 为最高，5 为最低
     */
    public String getXPriority() {
        return xPriority;
    }

    /**
     * 获取 {@code Importance} 取值。
     *
     * @return High、Normal 或 Low
     */
    public String getImportance() {
        return importance;
    }

    /**
     * 获取 {@code Priority} 取值。
     *
     * @return urgent、normal 或 non-urgent
     */
    public String getPriority() {
        return priority;
    }
}
