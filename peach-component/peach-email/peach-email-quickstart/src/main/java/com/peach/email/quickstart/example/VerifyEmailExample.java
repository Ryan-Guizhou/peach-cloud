package com.peach.email.quickstart.example;

import com.peach.email.core.TransportStatus;
import com.peach.email.service.MailClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 提前校验邮件通道可用性，避免把配置或网络问题拖到发送时才暴露。
 *
 * <p>校验只建立连接并认证，不发送任何邮件。适合放在启动自检、健康检查或
 * 大批量发送前的预检，不适合每封邮件都调用。</p>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:10
 */
@Slf4j
@Service
public class VerifyEmailExample {

    private final MailClient mailClient;

    /**
     * 注入邮件发送服务。
     *
     * @param mailClient 邮件发送服务
     */
    public VerifyEmailExample(MailClient mailClient) {
        this.mailClient = mailClient;
    }

    /**
     * 校验指定提供商并返回结果。
     *
     * @param provider 提供商别名
     * @return 校验结果
     */
    public TransportStatus verify(String provider) {
        TransportStatus status = mailClient.verify(provider);
        log.info("verify provider={}, available={}, detail={}, costMillis={}",
                provider, status.available(), status.detail(), status.durationMillis());
        return status;
    }

    /**
     * 校验全部已注册提供商，定位哪些通道当前不可用。
     *
     * @return 提供商别名到校验结果的有序映射
     */
    public Map<String, TransportStatus> verifyAll() {
        Map<String, TransportStatus> statuses = mailClient.verifyAll();
        statuses.forEach((provider, status) -> log.info(
                "verifyAll provider={}, available={}, detail={}",
                provider, status.available(), status.detail()));
        return statuses;
    }
}
