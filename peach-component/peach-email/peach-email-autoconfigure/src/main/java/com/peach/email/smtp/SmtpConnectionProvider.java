package com.peach.email.smtp;

import com.peach.email.core.EmailContext;

import jakarta.mail.Session;
import jakarta.mail.MessagingException;
import jakarta.mail.Transport;

/**
 * 连接提供者：决定获取与释放连接的策略。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/9 18:25
 */
public interface SmtpConnectionProvider {
    /**
     * 获取已连接的 Transport（可能为新建或复用）
     *
     * @param session 当前会话
     * @param context 调用上下文
     * @return 邮件传输通道
     */
    Transport acquire(Session session, EmailContext context) throws MessagingException;
    /**
     * 释放 Transport（可选择关闭或保留）
     *
     * @param transport 传输通道
     */
    void release(Transport transport);
}

