package com.peach.auth.service;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.RoleFunctionAuthDTO;
import com.peach.auth.qo.AuthFunctionQO;
import com.peach.auth.vo.AuthFunctionVO;
import com.peach.common.constant.ValidationMessageKey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * 认证功能点的维护契约，承载功能编码与授权标识的增删改查。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:25
 */
public interface IAuthFunctionService {

    /**
     * 分页查询功能授权关系。
     *
     * @param authFunctionQO 功能授权条件
     * @return 功能授权分页数据
     */
    PageInfo<AuthFunctionVO> pageList(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid AuthFunctionQO authFunctionQO);

    /**
     * 保存角色与功能的绑定关系。
     *
     * @param roleFunctionAuthDTO 角色功能授权命令
     */
    void saveRoleFunctions(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RoleFunctionAuthDTO roleFunctionAuthDTO);
}
