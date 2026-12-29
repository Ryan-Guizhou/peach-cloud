package com.peach.auth.qo;

import java.io.Serial;

import com.peach.common.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * 用户查询参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 17:13
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "用户查询参数")
public class UserQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = -3295610003734086092L;

    @Schema(description = "用户ID")
    private String userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户账号")
    private String userCode;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "默认机构ID")
    private String defaultOrgId;

    @Schema(description = "用户ID集合")
    private List<String> userIdList;

    @Schema(description = "查询机构，由服务端当前上下文覆盖")
    private String orgId;
}
