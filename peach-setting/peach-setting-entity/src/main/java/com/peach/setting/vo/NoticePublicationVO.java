package com.peach.setting.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.peach.setting.entity.NoticePublicationDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 公告卡片与统计视图。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:36
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "公告发布与统计视图")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NoticePublicationVO extends NoticePublicationDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 93183671649802751L;

    @Schema(description = "当前语言标题")
    private String title;

    @Schema(description = "当前语言正文")
    private String content;

    @Schema(description = "接收卡片摘要，预览不计为已读")
    private String summary;

    @Schema(description = "机构接收人次")
    private Long recipientCount;

    @Schema(description = "机构已读人次")
    private Long readCount;

    @Schema(description = "去重接收人数")
    private Long uniqueRecipientCount;

    @Schema(description = "去重已读人数")
    private Long uniqueReadCount;

    @Schema(description = "当前用户阅读时间")
    private String readTime;
}
