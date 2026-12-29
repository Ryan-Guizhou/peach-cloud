package com.peach.auth.service;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.OrganizationDTO;
import com.peach.auth.qo.OrganizationQO;
import com.peach.auth.vo.OrganizationVO;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.ConvertGroup;

/**
 * IOrganization服务类。
 * 提供机构的分页查询、单条查询和基础增删改能力。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
public interface IOrganizationService {

    /**
     * 分页查询机构列表。
     *
     * @param organizationQO 查询条件，包含机构编码、机构名称等过滤字段
     * @return 机构分页结果
     */
    PageInfo<OrganizationVO> pageList(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid OrganizationQO organizationQO);

    /**
     * 根据机构ID查询机构详情。
     *
     * @param id 机构ID
     * @return 机构详情
     */
    OrganizationVO selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增机构。
     *
     * @param organizationDTO 机构新增参数
     */
    void add(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) OrganizationDTO organizationDTO);

    /**
     * 根据机构ID删除机构。
     *
     * @param id 机构ID
     */
    void delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 更新机构。
     *
     * @param organizationDTO 机构更新参数
     */
    void update(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) OrganizationDTO organizationDTO);
}
