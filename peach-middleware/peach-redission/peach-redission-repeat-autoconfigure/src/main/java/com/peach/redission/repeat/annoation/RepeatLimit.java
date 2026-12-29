package com.peach.redission.repeat.annoation;


import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


/**
 * 为业务方法指定防重复提交策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/22 11:11
 */
@Documented
@Target(value = {ElementType.TYPE, ElementType.METHOD})
@Retention(value = RetentionPolicy.RUNTIME)
public @interface RepeatLimit {

    /** 防止交互界面连续双击，同一业务键成功后保留两秒。 */
    long INTERACTIVE_SECONDS = 2L;

    /** 业务名称，用于隔离不同操作。 */
    String name() default "";

    /** 按业务身份顺序声明的参数表达式。 */
    String[] keys();

    /** 使用可信机构和资源摘要，关闭时沿用旧键协议。 */
    boolean scoped() default false;

    /** 成功标记保留秒数，零表示仅在并发执行期间互斥。 */
    long durationTime() default 0L;

    /** 旧键模式下拒绝重复提交时的提示。 */
    String message() default "Submission is too frequent. Please try again later";
}
