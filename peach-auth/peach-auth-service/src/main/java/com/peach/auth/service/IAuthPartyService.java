package com.peach.auth.service;

import com.peach.auth.dto.UserRoleAuthDTO;
import com.peach.auth.qo.AuthPartyQO;
import com.peach.auth.vo.AuthPartyVO;
import com.peach.common.constant.ValidationMessageKey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 用户角色绑定服务。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/9 15:31
 */
public interface IAuthPartyService {

    /**
     * 列出用户已有的角色授权。
     *
     * @param authPartyQO 主体授权条件
     * @return 已绑定的角色关系
     */
    List<AuthPartyVO> listUserRoles(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid AuthPartyQO authPartyQO);

    /**
     * 保存用户与角色的绑定关系。
     *
     * @param userRoleAuthDTO 用户角色绑定命令
     */
    void saveUserRoles(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid UserRoleAuthDTO userRoleAuthDTO);
}
