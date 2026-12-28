package com.peach.setting.entity;

import com.peach.common.PeachDO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serial;
import java.io.Serializable;

/**
 * 公告不可变发布内容及可撤回状态。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:36
 */
@Data
@Entity
@Table(name = "PEACH_NOTICE_PUBLICATION")
@Schema(description = "公告发布版本")
@EqualsAndHashCode(callSuper = true)
public class NoticePublicationDO extends PeachDO implements Serializable {

    @Serial
    private static final long serialVersionUID = 83183671649802751L;

    @Id
    @Column(name = "ID")
    @Schema(description = "发布ID")
    private String id;

    @Column(name = "NOTICE_ID")
    @Schema(description = "公告ID")
    private String noticeId;

    @Column(name = "ORG_ID")
    @Schema(description = "发布机构")
    private String orgId;

    @Column(name = "VERSION")
    @Schema(description = "发布版本")
    private Integer version;

    @Column(name = "PUBLISH_STATUS")
    @Schema(description = "发布状态")
    private String publishStatus;

    @Column(name = "TITLE_JSON")
    @Schema(description = "标题翻译快照")
    private String titleJson;

    @Column(name = "CONTENT_JSON")
    @Schema(description = "正文翻译快照")
    private String contentJson;

    @Column(name = "TARGET_TYPE")
    @Schema(description = "受众类型")
    private String targetType;

    @Column(name = "TARGET_JSON")
    @Schema(description = "受众规则快照")
    private String targetJson;

    @Column(name = "EFFECTIVE_FROM")
    @Schema(description = "生效开始")
    private String effectiveFrom;

    @Column(name = "EFFECTIVE_TO")
    @Schema(description = "生效结束")
    private String effectiveTo;

    @Column(name = "IS_DELETE")
    @Schema(description = "是否删除")
    private Integer isDelete;
}
