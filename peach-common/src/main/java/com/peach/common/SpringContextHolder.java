package com.peach.common;

import com.peach.common.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 保存当前进程里最近启动的 Spring 容器，供无法构造器注入的静态入口按类型或名称取得 Bean。
 * 能注入的业务类继续使用构造器注入。容器尚未刷新时获取操作抛出 IllegalStateException；
 * Bean 不存在或类型不匹配时抛出 BeansException。后启动的容器会覆盖先前保存的容器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/11 11:02
 */
@Slf4j
@Component
public final class SpringContextHolder implements ApplicationContextAware {

    private static volatile ApplicationContext applicationContext;

    private SpringContextHolder() {
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        SpringContextHolder.applicationContext = applicationContext;
    }

    /**
     * 返回当前容器。容器尚未刷新时抛出 IllegalStateException。
     *
     * @return 当前 ApplicationContext
     */
    public static ApplicationContext getApplicationContext() {
        return requireContext();
    }

    /**
     * 按类型取得唯一 Bean。类型为空时抛出 IllegalArgumentException，容器尚未刷新时抛出 IllegalStateException，
     * Bean 不存在或不唯一时抛出 BeansException。
     *
     * @param type Bean 类型
     * @param <T>  Bean 类型
     * @return 匹配的 Bean
     */
    public static <T> T getBean(Class<T> type) {
        if (type == null) {
            log.error("Bean type must not be null");
            throw new IllegalArgumentException("Bean type must not be null");
        }
        return requireContext().getBean(type);
    }

    /**
     * 按名称取得 Bean。名称为空时抛出 IllegalArgumentException，容器尚未刷新时抛出 IllegalStateException，
     * Bean 不存在时抛出 BeansException。
     *
     * @param name Bean 名称
     * @return 匹配的 Bean
     */
    public static Object getBean(String name) {
        if (StringUtil.isBlank(name)) {
            log.error("Bean name must not be blank");
            throw new IllegalArgumentException("Bean name must not be blank");
        }
        return requireContext().getBean(name);
    }

    /**
     * 按名称和类型取得 Bean。名称或类型为空时抛出 IllegalArgumentException，容器尚未刷新时抛出 IllegalStateException，
     * Bean 不存在或类型不匹配时抛出 BeansException。
     *
     * @param name Bean 名称
     * @param type Bean 类型
     * @param <T>  Bean 类型
     * @return 匹配的 Bean
     */
    public static <T> T getBean(String name, Class<T> type) {
        if (StringUtil.isBlank(name)) {
            log.error("Bean name must not be blank");
            throw new IllegalArgumentException("Bean name must not be blank");
        }
        if (type == null) {
            log.error("Bean type must not be null");
            throw new IllegalArgumentException("Bean type must not be null");
        }
        return requireContext().getBean(name, type);
    }

    /**
     * 按类型取得全部 Bean。没有匹配项时返回空 Map。类型为空时抛出 IllegalArgumentException，
     * 容器尚未刷新时抛出 IllegalStateException。
     *
     * @param type Bean 类型
     * @param <T>  Bean 类型
     * @return 名称到 Bean 的映射
     */
    public static <T> Map<String, T> getBeansOfType(Class<T> type) {
        if (type == null) {
            log.error("Bean type must not be null");
            throw new IllegalArgumentException("Bean type must not be null");
        }
        return requireContext().getBeansOfType(type);
    }

    /**
     * 判断当前容器是否包含指定名称的 Bean。名称为空时抛出 IllegalArgumentException，
     * 容器尚未刷新时抛出 IllegalStateException。
     *
     * @param name Bean 名称
     * @return 存在时返回 true
     */
    public static boolean containsBean(String name) {
        if (StringUtil.isBlank(name)) {
            log.error("Bean name must not be blank");
            throw new IllegalArgumentException("Bean name must not be blank");
        }
        return requireContext().containsBean(name);
    }

    /**
     * 读取已保存的容器。容器尚未刷新时抛出 IllegalStateException。
     *
     * @return 当前 ApplicationContext
     */
    private static ApplicationContext requireContext() {
        ApplicationContext context = applicationContext;
        if (context == null) {
            log.error("Spring application context is not available");
            throw new IllegalStateException("Spring application context is not available");
        }
        return context;
    }
}
