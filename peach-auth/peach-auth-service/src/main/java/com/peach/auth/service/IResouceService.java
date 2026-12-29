package com.peach.auth.service;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.ResourceDTO;
import com.peach.auth.qo.ResourceQO;
import com.peach.auth.vo.ResourceVO;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.ConvertGroup;

/**
 * IResouce服务类。
 * 提供资源分页、查询以及基础增删改能力。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:34
 */
public interface IResouceService {

    /**
     * 分页查询资源列表。
     *
     * @param resourceQO 查询条件
     * @return 分页结果
     */
    PageInfo<ResourceVO> pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid ResourceQO resourceQO);

    /**
     * 根据ID查询资源。
     *
     * @param id 资源ID
     * @return 资源信息
     */
    ResourceVO selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增资源。
     *
     * @param resourceDTO 资源实体
     */
    void add(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) ResourceDTO resourceDTO);

    /**
     * 根据ID删除资源。
     *
     * @param id 资源ID
     */
    void delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 更新资源。
     *
     * @param resourceDTO 资源实体
     */
    void update(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) ResourceDTO resourceDTO);
}
