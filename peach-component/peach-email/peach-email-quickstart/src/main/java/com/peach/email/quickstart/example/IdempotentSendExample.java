package com.peach.email.quickstart.example;

import com.peach.email.core.EmailMessage;
import com.peach.email.core.SendResult;
import com.peach.email.service.EmailSendService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * {@link EmailSendService#sendAuto} 幂等：相同业务键第二次调用不再走 Transport。
 *
 * 默认 {@code IdempotencyStore} 是进程内内存实现，不能作为多实例持久化保证。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/11 18:10
 */
@Slf4j
@Service
public class IdempotentSendExample {

    private final EmailSendService emailSendService;
    private final String from;
    private final String to;

    /**
     * 绑定演示重复发送的邮件服务。
     *
     * @param emailSendService 邮件发送服务
     * @param from 来源地址
     * @param to 目标地址
     */
    public IdempotentSendExample(EmailSendService emailSendService,
                                 @Value("${quickstart.email.demo.from}") String from,
                                 @Value("${quickstart.email.demo.to}") String to) {
        this.emailSendService = emailSendService;
        this.from = from;
        this.to = to;
    }

    /**
     * 使用同一幂等键连续调用两次 {@code sendAuto}。
     *
     * @param idempotencyKey 稳定业务幂等键
     * @return 两次调用结果；真实外发次数由测试传输或服务商记录观察
     */
    public List<SendResult> sendTwice(String idempotencyKey) {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .subject("Idempotent notice")
                .text("Idempotent body.")
                .idempotencyKey(idempotencyKey)
                .build();
        SendResult first = emailSendService.sendAuto(message);
        SendResult second = emailSendService.sendAuto(message);
        log.info("Idempotent send completed, firstSuccess={}, secondSuccess={}",
                first.isSuccess(), second.isSuccess());
        return List.of(first, second);
    }
}
