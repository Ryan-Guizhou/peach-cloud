package com.peach.email.quickstart.example;

import com.peach.email.core.Addresses;
import com.peach.email.core.BatchSendResult;
import com.peach.email.core.EmailMessage;
import com.peach.email.core.SendResult;
import com.peach.email.service.MailClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 收件人类型与批量投递示例：主送、抄送、密送与逐人投递。
 *
 * <p>三种收件人语义不同，不能混用：</p>
 * <ul>
 *     <li><b>to</b>：主要收件人，所有收件人可见。</li>
 *     <li><b>cc</b>：抄送，所有收件人可见，表示知会。</li>
 *     <li><b>bcc</b>：密送，<b>不出现在任何可见头部</b>，只作为 SMTP 信封收件人投递。
 *         收件人无法从原始邮件中看到密送名单，这是它的唯一价值。</li>
 * </ul>
 *
 * <p>验证密送是否生效的正确方法：用两个不同的真实地址，一个放 to、一个放 bcc，
 * 然后检查 to 那个邮箱收到的邮件头部里是否有 bcc 地址。若两者相同则无法区分。</p>
 *
 * <p>批量投递有两种策略，成本差异显著：</p>
 * <ul>
 *     <li><b>一次投递</b>：把地址都放进 to/cc/bcc，服务端一次分发，连接数不变。</li>
 *     <li><b>逐人投递</b>：{@code sendEach} 为每个地址单独投递，各自有独立结果，
 *         单个失败不影响其余，代价是连接数与发送量按人数放大。</li>
 * </ul>
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/30 18:10
 */
@Slf4j
@Service
public class BatchEmailExample {

    private final MailClient mailClient;
    private final String provider;
    private final String from;
    private final String to;
    private final List<String> cc;
    private final List<String> bcc;

    /**
     * 注入批量示例所需的发送依赖。
     *
     * @param mailClient 邮件发送服务
     * @param provider 提供商别名
     * @param from 发件人
     * @param to 主收件人
     * @param cc 抄送地址，逗号分隔
     * @param bcc 密送地址，逗号分隔
     */
    public BatchEmailExample(MailClient mailClient,
                             @Value("${quickstart.email.demo.provider}") String provider,
                             @Value("${quickstart.email.demo.from}") String from,
                             @Value("${quickstart.email.demo.to}") String to,
                             @Value("${quickstart.email.demo.cc:}") String cc,
                             @Value("${quickstart.email.demo.bcc:}") String bcc) {
        this.mailClient = mailClient;
        this.provider = provider;
        this.from = from;
        this.to = to;
        this.cc = Addresses.split(cc);
        this.bcc = Addresses.split(bcc);
    }

    /**
     * 一次投递同时使用主送、抄送与密送。
     *
     * <p>密送地址不会出现在任何可见头部，只有主送与抄送可见。</p>
     *
     * @return 发送结果
     */
    public SendResult sendWithCcAndBcc() {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .cc(cc)
                .bcc(bcc)
                .subject("Peach recipients demo")
                .text("This mail is sent once with to, cc and bcc.\n"
                        + "BCC recipients are invisible in the message headers.")
                .build();
        SendResult result = mailClient.send(provider, message);
        log.info("sendWithCcAndBcc success={}, provider={}, toCount={}, ccCount={}, bccCount={}",
                result.isSuccess(), result.getProvider(),
                1, cc.size(), bcc.size());
        if (bcc.isEmpty()) {
            log.warn("No bcc configured, set quickstart.email.demo.bcc to verify bcc hiding");
        }
        return result;
    }

    /**
     * 仅使用抄送发送，用于对比抄送与密送的可见性差异。
     *
     * @return 发送结果
     */
    public SendResult sendCcOnly() {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(List.of(to))
                .cc(cc.isEmpty() ? List.of(to) : cc)
                .subject("Peach cc demo")
                .text("This mail uses cc only. Every recipient can see the cc list.")
                .build();
        SendResult result = mailClient.send(provider, message);
        log.info("sendCcOnly success={}, provider={}, ccCount={}",
                result.isSuccess(), result.getProvider(), message.getCc().size());
        return result;
    }

    /**
     * 逐收件人独立投递，各自记录结果。
     *
     * <p>适合需要逐人送达确认或个性化内容的场景；单个失败不影响其余收件人。</p>
     *
     * @param recipients 收件人列表
     * @return 逐收件人结果
     */
    public BatchSendResult sendEach(List<String> recipients) {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(recipients)
                .subject("Peach individual notice")
                .text("This mail is delivered to each recipient separately.")
                .build();
        BatchSendResult result = mailClient.sendEach(message, provider);
        log.info("sendEach total={}, success={}, failure={}",
                result.total(), result.successCount(), result.failureCount());
        result.failures().forEach(item -> log.warn(
                "recipient failed, recipient={}, phase={}",
                item.recipient(), item.result().getFailureKind()));
        return result;
    }

    /**
     * 一次投递发送给多个主收件人，成本最低。
     *
     * @param recipients 收件人列表
     * @return 发送结果
     */
    public SendResult sendToMany(List<String> recipients) {
        EmailMessage message = EmailMessage.builder()
                .from(from)
                .to(recipients)
                .subject("Peach broadcast notice")
                .text("This mail is delivered once and fanned out by the mail server.")
                .build();
        SendResult result = mailClient.send(provider, message);
        log.info("sendToMany success={}, provider={}, toCount={}",
                result.isSuccess(), result.getProvider(), recipients.size());
        return result;
    }
}
