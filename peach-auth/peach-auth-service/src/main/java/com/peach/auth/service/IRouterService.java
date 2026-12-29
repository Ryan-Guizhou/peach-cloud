package com.peach.auth.service;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.RouterDTO;
import com.peach.auth.qo.RouterQO;
import com.peach.auth.vo.RouterVO;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.ConvertGroup;

/**
 * IRouter服务类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:25
 */
public interface IRouterService {

    /**
     * 按标识删除路由定义。
     *
     * @param id 目标标识
     */
    void delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 更新已有路由的可编辑属性。
     *
     * @param routerDTO 路由定义
     */
    void update(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) RouterDTO routerDTO);

    /**
     * 创建路由并分配业务编码。
     *
     * @param routerDTO 路由定义
     */
    void add(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) RouterDTO routerDTO);

    /**
     * 读取指定路由的详情。
     *
     * @param id 目标标识
     * @return 路由详情
     */
    RouterVO selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 分页检索路由定义。
     *
     * @param routerQO 路由筛选条件
     * @return 路由分页数据
     */
    PageInfo<RouterVO> pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RouterQO routerQO);

    /**
     * 检查路由编码是否已被其他记录占用。
     *
     * @param routerDTO 路由定义
     * @return 编码已被占用时为 true
     */
    boolean uniqueRouterCode(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid RouterDTO routerDTO);
}
