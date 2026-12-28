package com.peach.setting.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 公告阅读明细及待触达记录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:36
 */
@Data
@Schema(description = "公告接收与阅读明细")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NoticeRecipientVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 193183671649802751L;

    @Schema(description = "发布ID")
    private String publicationId;

    @Schema(description = "机构ID")
    private String orgId;

    @Schema(description = "用户ID")
    private String userId;

    @Schema(description = "用户名称")
    private String userName;

    @Schema(description = "首次阅读时间")
    private String readTime;

    @Schema(description = "事件类型")
    private String eventType;

    @Schema(description = "发布者ID")
    private String creatorId;
}
