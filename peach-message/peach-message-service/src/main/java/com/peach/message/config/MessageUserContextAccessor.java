package com.peach.message.config;

import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import io.micrometer.context.ContextRegistry;
import io.micrometer.context.ThreadLocalAccessor;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

/**
 * 将响应式请求上下文桥接到业务审计线程上下文，并在离开操作符时恢复或清理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 19:30
 */
@Component
public class MessageUserContextAccessor implements ThreadLocalAccessor<UserContext>, InitializingBean, DisposableBean {

    /**
     * Reactor 上下文中保存本次请求身份的独立键。
     */
    static final String KEY = "peach.message.user-context";

    @Override
    public Object key() {
        return KEY;
    }

    @Override
    public UserContext getValue() {
        return SecurityContextHolder.get();
    }

    @Override
    public void setValue(UserContext value) {
        SecurityContextHolder.set(value);
    }

    @Override
    public void setValue() {
        SecurityContextHolder.clear();
    }

    @Override
    public void afterPropertiesSet() {
        ContextRegistry.getInstance().registerThreadLocalAccessor(this);
    }

    @Override
    public void destroy() {
        ContextRegistry.getInstance().removeThreadLocalAccessor(KEY);
    }
}
