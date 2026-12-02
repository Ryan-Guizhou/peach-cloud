package com.peach.auth.service.support;

import com.peach.common.exception.BusinessException;
import com.peach.common.util.StringUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.email.core.EmailMessage;
import com.peach.email.service.EmailSendService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * 一次性验证的真实邮件与受控短信投递；未配置或投递失败明确拒绝。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@Indexed
@Component
@RequiredArgsConstructor
public class AccountChallengeDelivery {
    private final ObjectProvider<EmailSendService> emails;
    private final Environment environment;

    /** 邀请通知只引导本人激活或登录确认，不携带密码、验证码或业务令牌。 */
    public void sendInvitation(String target, String userCode, String deliveryId) {
        EmailSendService sender = emails.getIfAvailable();
        String from = environment.getProperty("peach.auth.identity.email-from");
        String application = environment.getProperty("peach.auth.identity.application-url");
        ThrowUtil.throwIf(sender == null || StringUtil.isBlank(from) || StringUtil.isBlank(application),
                () -> new BusinessException("Invitation delivery is not configured"));
        try {
            URI uri = URI.create(application);
            ThrowUtil.throwIf(!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                            || uri.getQuery() != null || uri.getFragment() != null,
                    () -> new BusinessException("Invalid invitation application URL"));
            var result = sender.sendAuto(EmailMessage.builder().from(from).to(List.of(target))
                    .subject("Peach Cloud membership invitation")
                    .text("You have been invited to a Peach Cloud workspace. Your account is " + userCode
                            + ". Open " + application + " and choose Activate invited account if this is a new account. "
                            + "For an existing account, sign in with your own credentials and confirm the invitation. "
                            + "This invitation does not grant permissions until you accept and a role is assigned.")
                    .idempotencyKey("member-invitation:" + deliveryId).build());
            ThrowUtil.throwIf(result == null || !result.isSuccess(),
                    () -> new BusinessException("Invitation delivery failed"));
        } catch (RuntimeException exception) {
            throw new BusinessException("Invitation delivery is unavailable");
        }
    }

    /** 邮件复用EmailSendService；短信仅调用部署配置的HTTPS服务，不接受请求提供地址。 */
    public void send(String type, String target, String code, String challengeId) {
        try {
            if ("EMAIL".equals(type)) {
                EmailSendService sender = emails.getIfAvailable();
                String from = environment.getProperty("peach.auth.identity.email-from");
                ThrowUtil.throwIf(sender == null || StringUtil.isBlank(from),
                        () -> new BusinessException("Verification delivery is not configured"));
                var result = sender.sendAuto(EmailMessage.builder().from(from).to(List.of(target))
                        .subject("Peach Cloud identity verification")
                        .text("Your verification code is " + code + ". It expires in 5 minutes. Do not share this code.")
                        .idempotencyKey("identity:" + challengeId).build());
                ThrowUtil.throwIf(result == null || !result.isSuccess(),
                        () -> new BusinessException("Verification delivery failed"));
                return;
            }

            String endpoint = environment.getProperty("peach.auth.identity.sms-endpoint");
            String token = environment.getProperty("peach.auth.identity.sms-token");
            ThrowUtil.throwIf(StringUtil.isBlank(endpoint) || StringUtil.isBlank(token),
                    () -> new BusinessException("SMS verification is not configured"));
            URI uri = URI.create(endpoint);
            ThrowUtil.throwIf(!"https".equals(uri.getScheme()) || uri.getUserInfo() != null || uri.getHost() == null,
                    () -> new BusinessException("Invalid SMS verification endpoint"));
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
            JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(client);
            requests.setReadTimeout(Duration.ofSeconds(5));
            RestClient.builder().requestFactory(requests).build().post().uri(uri)
                    .headers(headers -> headers.setBearerAuth(token))
                    .body(Map.of("recipient", target, "code", code, "requestId", challengeId, "expiresInSeconds", 300))
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException exception) {
            // 外部响应和异常可能含收件人或凭证，不向日志和调用方传递原始原因。
            throw new BusinessException("Verification delivery is unavailable");
        }
    }
}
