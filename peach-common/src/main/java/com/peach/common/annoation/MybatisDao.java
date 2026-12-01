package com.peach.common.annoation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记 Dao 接口，供组件扫描注册。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/13 11:52
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface MybatisDao {

}
