package com.peach.fileservice.rest.internal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.common.PeachGroup;
import com.peach.common.response.Response;
import com.peach.fileservice.common.FileApiConstant;
import com.peach.fileservice.dto.CloudStorageInstanceSaveDTO;
import com.peach.fileservice.qo.CloudStorageInstanceQO;
import com.peach.fileservice.service.ICloudStorageInstanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotBlank;

/**
 * 云存储实例管理。
 * 提供云存储实例的新增、修改、删除、启停、连通性测试和查询接口，仅负责实例配置管理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:01
 */
@Slf4j
@Validated
@RestController
@RequestMapping(FileApiConstant.INTERNAL_STORAGE_INSTANCE_PREFIX)
@Tag(name = "CloudStorageInstanceController", description = "云存储实例管理")
@RequiredArgsConstructor
public class CloudStorageInstanceController {

    private final ICloudStorageInstanceService cloudStorageService;

    @PostMapping
    @Operation(summary = "新增云存储实例")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增云存储实例,实例名称:['+#p0.instanceName+']'")
    public Response add(@Validated(PeachGroup.InsertGroup.class) @RequestBody CloudStorageInstanceSaveDTO data) {
        log.info("Creating cloud storage instance, instanceName={}", data.getInstanceName());
        return Response.success(cloudStorageService.add(data));
    }

    @PutMapping
    @Operation(summary = "更新云存储实例")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'更新云存储实例,实例ID:['+#p0.instanceId+'],实例名称:['+#p0.instanceName+']'")
    public Response update(@Validated(PeachGroup.UpdateGroup.class) @RequestBody CloudStorageInstanceSaveDTO data) {
        log.info("Updating cloud storage instance, instanceId={}, instanceName={}", data.getInstanceId(), data.getInstanceName());
        return Response.success(cloudStorageService.update(data));
    }

    /**
     * 删除指定云存储实例，引用中的实例由业务层拒绝。
     *
     * @param instanceId 云存储实例 ID
     * @return 删除结果
     */
    @DeleteMapping(FileApiConstant.INSTANCE_ID)
    @Operation(summary = "删除云存储实例")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除云存储实例,实例ID:['+#p0+']'")
    public Response delete(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String instanceId) {
        log.info("Deleting cloud storage instance, instanceId={}", instanceId);
        cloudStorageService.delete(instanceId);
        return Response.success();
    }

    /**
     * 启用指定云存储实例，凭证缺失时由业务层拒绝。
     *
     * @param instanceId 云存储实例 ID
     * @return 启用结果
     */
    @PostMapping(FileApiConstant.INSTANCE_ID_ENABLE)
    @Operation(summary = "启用云存储实例")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'启用云存储实例,实例ID:['+#p0+']'")
    public Response enable(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String instanceId) {
        log.info("Enabling cloud storage instance, instanceId={}", instanceId);
        cloudStorageService.enable(instanceId);
        return Response.success();
    }

    /**
     * 禁用指定云存储实例，已禁用的实例重复操作保持幂等。
     *
     * @param instanceId 云存储实例 ID
     * @return 禁用结果
     */
    @PostMapping(FileApiConstant.INSTANCE_ID_DISABLE)
    @Operation(summary = "禁用云存储实例")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'禁用云存储实例,实例ID:['+#p0+']'")
    public Response disable(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String instanceId) {
        log.info("Disabling cloud storage instance, instanceId={}", instanceId);
        cloudStorageService.disable(instanceId);
        return Response.success();
    }

    @PostMapping(FileApiConstant.TEST_CONNECTION)
    @Operation(summary = "测试云存储连通性")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'测试云存储连通性,实例名称:['+#p0.instanceName+']'")
    public Response testConnection(@Validated(PeachGroup.InsertGroup.class) @RequestBody CloudStorageInstanceSaveDTO data) {
        log.info("Testing cloud storage connectivity, instanceName={}", data.getInstanceName());
        return Response.success(cloudStorageService.testConnection(data));
    }

    @GetMapping(FileApiConstant.INSTANCE_ID)
    @Operation(summary = "根据实例ID查询云存储实例")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'查询云存储实例,实例ID:['+#p0+']'")
    public Response selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String instanceId) {
        log.info("Fetching cloud storage instance, instanceId={}", instanceId);
        return Response.success(cloudStorageService.selectById(instanceId));
    }

    /**
     * 按可选条件查询当前机构的存储实例。
     *
     * @param data 实例筛选条件，可省略
     * @return 匹配的存储实例列表
     */
    @PostMapping(FileApiConstant.LIST)
    @Operation(summary = "查询云存储实例列表")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'查询云存储实例列表'")
    public Response list(@Valid @RequestBody(required = false) CloudStorageInstanceQO data) {
        log.info("Listing cloud storage instances, instanceName={}, storeType={}, enabled={}",
                data == null ? null : data.getInstanceName(),
                data == null ? null : data.getStoreType(),
                data == null ? null : data.getEnabled());
        return Response.success(cloudStorageService.list(data));
    }

    @GetMapping(FileApiConstant.LIST_ENABLED)
    @Operation(summary = "Listing enabled cloud storage instances")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'查询已启用云存储实例列表'")
    public Response listEnabled() {
        log.info("Listing enabled cloud storage instances");
        return Response.success(cloudStorageService.listEnabled());
    }
}
