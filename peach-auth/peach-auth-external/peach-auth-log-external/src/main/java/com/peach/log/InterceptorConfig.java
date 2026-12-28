package com.peach.log;


import com.peach.log.annoation.UserOperLog;
import com.peach.log.interceptor.UserOperLogInterceptor;
import org.aopalliance.aop.Advice;
import org.springframework.aop.Advisor;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

/**
 * 拦截器配置类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 18:10
 */
@Component
public class InterceptorConfig {

    /**
     * 为操作日志注解注册拦截规则。
     *
     * @return 操作日志拦截配置
     */
    @Bean
    public Advisor userOperLogAdvisor() {
        UserOperLogInterceptor userOperLogInterceptor = new UserOperLogInterceptor();
        AnnotationMatchingPointcut pointcut = AnnotationMatchingPointcut.forMethodAnnotation(UserOperLog.class);
        return buildAdvisor(userOperLogInterceptor, pointcut);
    }

    /**
     * 将通知与切点组装成 Spring 顾问。
     *
     * @param advice 拦截通知
     * @param pointcut 匹配切点
     * @return 已绑定切点的通知
     */
    private Advisor buildAdvisor(Advice advice, Pointcut pointcut) {
        DefaultPointcutAdvisor advisor = new DefaultPointcutAdvisor();
        advisor.setAdvice(advice);
        advisor.setPointcut(pointcut);
        return advisor;
    }
}
