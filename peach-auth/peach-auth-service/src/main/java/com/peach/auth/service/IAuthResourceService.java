package com.peach.auth.service;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.RoleResourceAuthDTO;
import com.peach.auth.qo.AuthResourceQO;
import com.peach.auth.vo.AuthResourceVO;
import com.peach.common.constant.ValidationMessageKey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * 认证资源（接口与按钮）的维护契约，供角色授权时引用。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:25
 */
public interface IAuthResourceService {

    /**
     * 分页查询资源授权明细。
     *
     * @param authResourceQO 资源授权条件
     * @return 资源授权分页数据
     */
    PageInfo<AuthResourceVO> pageList(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid AuthResourceQO authResourceQO);

    /**
     * 保存角色在各功能下的资源权限。
     *
     * @param roleResourceAuthDTO 角色资源授权命令
     */
    void saveRoleResources(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleResourceAuthDTO roleResourceAuthDTO);
}
