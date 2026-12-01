package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.ToString;

import java.util.List;

/**
 * 第一阶段认证成功且需要选择机构时返回的最小信息，不包含业务令牌或权限。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 16:05
 */
@Getter
@Schema(description = "待选择登录空间")
public class LoginContextSelectionVO {

    @Schema(description = "登录状态")
    private final String loginState = "CONTEXT_REQUIRED";

    @ToString.Exclude
    @Schema(description = "一次性选择票据")
    private final String ticket;

    @Schema(description = "票据有效期，秒")
    private final long expiresInSeconds;

    @Schema(description = "当前已核验的可选空间")
    private final List<Choice> choices;

    public LoginContextSelectionVO(String ticket, long expiresInSeconds, List<Choice> choices) {
        this.ticket = ticket;
        this.expiresInSeconds = expiresInSeconds;
        this.choices = List.copyOf(choices);
    }

    /**
     * 可用空间或待接受邀请，邀请标识与版本由服务端写入一次性票据。
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/12/1 17:30
     */
    public record Choice(String tenantId, String tenantName, String orgId, String orgName,
                         String invitationId, Long invitationVersion) {

        public Choice(String tenantId, String tenantName, String orgId, String orgName) {
            this(tenantId, tenantName, orgId, orgName, null, null);
        }

        @JsonIgnore
        public boolean isInvitation() {
            return invitationId != null && invitationVersion != null;
        }
    }
}
