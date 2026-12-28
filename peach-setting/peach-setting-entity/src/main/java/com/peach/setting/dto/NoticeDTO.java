package com.peach.setting.dto;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.NoticeGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 公告草稿维护命令，新增要求编码与类型，更新只要求主键。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 21:50
 */
@Data
@Schema(description = "公告草稿维护命令")
public class NoticeDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -2915293324838728938L;

    @Schema(description = "通知ID")
    @NotBlank(groups = {NoticeGroup.UpdateGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String id;

    @Schema(description = "通知编码")
    @NotBlank(groups = {NoticeGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String noticeCode;

    @Schema(description = "标题消息Key")
    private String titleMessageKey;

    @Schema(description = "内容消息Key")
    private String contentMessageKey;

    @Schema(description = "简体中文标题；不传时沿用消息Key")
    @Size(max = 200, groups = {NoticeGroup.InsertGroup.class, NoticeGroup.UpdateGroup.class},
            message = ValidationMessageKey.FIELD_LENGTH)
    private String titleZh;

    @Schema(description = "简体中文正文")
    @Size(max = 20000, groups = {NoticeGroup.InsertGroup.class, NoticeGroup.UpdateGroup.class},
            message = ValidationMessageKey.FIELD_LENGTH)
    private String contentZh;

    @Schema(description = "英文标题")
    @Size(max = 200, groups = {NoticeGroup.InsertGroup.class, NoticeGroup.UpdateGroup.class},
            message = ValidationMessageKey.FIELD_LENGTH)
    private String titleEn;

    @Schema(description = "英文正文")
    @Size(max = 20000, groups = {NoticeGroup.InsertGroup.class, NoticeGroup.UpdateGroup.class},
            message = ValidationMessageKey.FIELD_LENGTH)
    private String contentEn;

    @Schema(description = "通知类型")
    @NotBlank(groups = {NoticeGroup.InsertGroup.class}, message = ValidationMessageKey.FIELD_REQUIRED)
    private String noticeType;

    @Schema(description = "优先级")
    private Integer priority;

    @Schema(description = "发布状态")
    private String publishStatus;

    @Schema(description = "生效开始时间")
    private String effectiveFrom;

    @Schema(description = "生效结束时间")
    private String effectiveTo;

    @Schema(description = "已读数量")
    private Integer readCount;

    @Schema(description = "是否启用收件箱")
    private Integer inboxEnabled;

    @Schema(description = "状态")
    private Integer status;
}
