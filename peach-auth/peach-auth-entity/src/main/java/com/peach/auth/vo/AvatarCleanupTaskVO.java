package com.peach.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 头像清理的持久任务投影，不包含文件访问地址。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Getter
@Setter
@Schema(description = "头像清理任务内部投影", hidden = true)
public class AvatarCleanupTaskVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 2178834057612096435L;

    @Schema(description = "补偿任务主键")
    private String id;
    @Schema(description = "头像所属账号ID")
    private String userId;
    @Schema(description = "待清理头像文件ID")
    private String fileId;
    @Schema(description = "任务并发版本")
    private Long version;
    @Schema(description = "已执行尝试次数")
    private Integer attempts;
}
