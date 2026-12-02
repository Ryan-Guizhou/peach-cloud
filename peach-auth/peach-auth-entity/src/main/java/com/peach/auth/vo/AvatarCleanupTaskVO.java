package com.peach.auth.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 头像清理的持久任务投影，不包含文件访问地址。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Getter
@Setter
public class AvatarCleanupTaskVO {
    private String id;
    private String userId;
    private String fileId;
    private Long version;
    private Integer attempts;
}
