package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 第一阶段认证成功且需要选择机构时返回的最小信息，不包含业务令牌或权限。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 16:05
 */
@Getter
@Schema(description = "待选择登录空间")
public class LoginContextSelectionVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5937018428659031374L;


    @Schema(description = "登录状态")
    private final String loginState = "CONTEXT_REQUIRED";

    @ToString.Exclude
    @Schema(description = "一次性选择票据")
    private final String ticket;

    @Schema(description = "票据有效期，秒")
    private final long expiresInSeconds;

    @Schema(description = "当前已核验的可选空间")
    private final List<Choice> choices;

    /**
     * 固化已核验的登录选择项，防止调用方修改待选择空间。
     * @param ticket 一次性登录选择票据
     * @param expiresInSeconds 票据剩余有效秒数
     * @param choices 已核验的可选空间
     */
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
                         String invitationId, Long invitationVersion, String authDomain,
                         String memberId, Long memberVersion) implements Serializable {

        @Serial
        private static final long serialVersionUID = 965872390145683217L;

        public Choice(String tenantId, String tenantName, String orgId, String orgName) {
            this(tenantId, tenantName, orgId, orgName, null, null, "TENANT", null, null);
        }

        public Choice(String tenantId, String tenantName, String orgId, String orgName,
                      String invitationId, Long invitationVersion) {
            this(tenantId, tenantName, orgId, orgName, invitationId, invitationVersion, "TENANT", null, null);
        }

        /**
         * 生成仅由服务端已核验成员构造的平台选择项。
         * @param memberId 平台成员主键
         * @param memberVersion 当前成员版本
         * @return 平台选择项
         */
        public static Choice platform(String memberId, Long memberVersion) {
            return new Choice(null, "平台治理", null, null, null, null, "PLATFORM", memberId, memberVersion);
        }

        @JsonIgnore
        public boolean isPlatform() {
            return "PLATFORM".equals(authDomain);
        }

        @JsonIgnore
        public boolean isInvitation() {
            return invitationId != null && invitationVersion != null;
        }
    }
}
