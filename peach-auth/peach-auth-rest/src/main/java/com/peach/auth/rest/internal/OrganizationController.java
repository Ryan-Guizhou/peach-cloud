package com.peach.auth.rest.internal;

import com.peach.common.PeachGroup;

import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.log.annoation.UserOperLog;
import com.peach.auth.dto.OrganizationDTO;
import com.peach.auth.dto.OrganizationChangeDTO;
import com.peach.auth.service.impl.OrganizationLifecycleService;
import com.peach.log.enums.UserLogEnum;
import com.peach.auth.qo.OrganizationQO;
import com.peach.auth.service.IOrganizationService;
import com.peach.auth.vo.OrganizationVO;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotBlank;

/**
 * 适配机构分页与维护请求，交由机构服务处理，不承载登录租户切换逻辑。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/8 14:10
 */
@Slf4j
@Indexed
@Validated
@RestController
@RequestMapping("/auth/organization")
@Tag(name = "OrganizationController", description = "机构管理")
@RequiredArgsConstructor
public class OrganizationController {

    private final IOrganizationService organizationService;

    private final OrganizationLifecycleService lifecycleService;

    @PostMapping("/pageList")
    @Operation(summary = "分页查询机构")
    public Response pageList(@RequestBody OrganizationQO organizationQO) {
        PageInfo<OrganizationVO> pageInfo = organizationService.pageList(organizationQO);
        return Response.success(pageInfo);
    }

    @GetMapping("/selectById")
    @Operation(summary = "根据机构ID查询机构")
    public Response selectById(@NotBlank(message = "Organization id must not be blank") String orgId) {
        OrganizationVO organizationVO = organizationService.selectById(orgId);
        return Response.success(organizationVO);
    }

    /**
     * 将新增分组校验后的请求交给机构服务，记录操作目标并向统一异常处理器传播失败。
     * @param organizationDTO 新增机构参数
     * @return 服务正常返回后的响应
     */
    @PostMapping("/add")
    @Operation(summary = "新增机构")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增机构信息,机构信息:['+#p0+']'")
    public Response add(@Validated({PeachGroup.InsertGroup.class}) @RequestBody OrganizationDTO organizationDTO) {
        log.info("Creating organization, orgCode={}", organizationDTO.getOrgCode());
        organizationService.add(organizationDTO);
        return Response.success();
    }

    /**
     * 将非空机构 ID 交给现有删除服务，并记录本次操作目标。
     * @param orgId 目标机构 ID
     * @return 服务正常返回后的响应
     */
    @DeleteMapping("/delById")
    @Operation(summary = "根据机构ID删除机构")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除机构信息,机构ID:['+#p0+']'")
    public Response delById(@NotBlank(message = "Organization id must not be blank") String orgId) {
        log.info("Deleting organization, orgId={}", orgId);
        organizationService.delById(orgId);
        return Response.success();
    }

    /**
     * 转交更新分组校验后的机构参数，服务失败时不返回成功响应。
     * @param organizationDTO 待更新的机构参数
     * @return 服务正常返回后的响应
     */
    @PostMapping("/update")
    @Operation(summary = "更新机构")
    @UserOperLog(moduleCode = UserLogEnum.Module.USERSERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.DEBUG, optContent = "'更新机构信息,机构信息:['+#p0+']'")
    public Response update(@Validated({PeachGroup.UpdateGroup.class}) @RequestBody OrganizationDTO organizationDTO) {
        log.info("Updating organization, orgId={}", organizationDTO.getOrgId());
        organizationService.update(organizationDTO);
        return Response.success();
    }
    @Operation(summary = "预览机构移动的影响范围")
    @PostMapping("/move/preview")
    public Response movePreview(@Validated @RequestBody OrganizationChangeDTO input) {
        return Response.success(lifecycleService.preview(input));
    }

    @Operation(summary = "确认预览版本后移动机构子树")
    @PostMapping("/move")
    public Response move(@Validated @RequestBody OrganizationChangeDTO input) {
        lifecycleService.move(input);
        return Response.success();
    }

    @Operation(summary = "修改机构状态")
    @PostMapping("/status")
    public Response status(@Validated @RequestBody OrganizationChangeDTO input) {
        lifecycleService.status(input);
        return Response.success();
    }
}
