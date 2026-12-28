package com.peach.setting.qo;

import com.peach.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serial;
import java.io.Serializable;

/**
 * 发布历史及接收卡片查询条件。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:36
 */
@Data
@Schema(description = "公告发布查询条件")
@EqualsAndHashCode(callSuper = true)
public class NoticePublicationQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 393183671649802751L;

    @Schema(description = "公告ID")
    private String noticeId;

    @Schema(description = "发布ID")
    private String publicationId;

    @Schema(description = "阅读状态")
    private Integer readFlag;

    @Schema(description = "阅读机构筛选")
    private String orgId;
}
