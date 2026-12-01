package com.peach.auth.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 当前角色成员与可分配的本机构用户，不包含其他角色的成员关系。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
@Data
@Schema(description = "角色成员")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoleMembersVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 5639201847563920184L;

    @Schema(description = "可分配用户")
    private List<UserVO> users;

    @Schema(description = "已加入该角色的用户编码")
    private List<String> userCodes;

    @Schema(description = "成员修订号")
    private String revision;
}
