package com.peach.fileservice.rest.internal;

import lombok.RequiredArgsConstructor;

import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.common.response.Response;
import com.peach.fileservice.common.FileApiConstant;
import com.peach.fileservice.dto.CloudStorageCreateDirectoryDTO;
import com.peach.fileservice.dto.CloudStorageDeleteDirectoryDTO;
import com.peach.fileservice.dto.CloudStorageDeleteObjectDTO;
import com.peach.fileservice.dto.CloudStorageListDTO;
import com.peach.fileservice.dto.CloudStorageUploadDTO;
import com.peach.fileservice.service.ICloudStorageBrowserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;

/**
 * 云存储浏览。
 * 提供云存储目录浏览、对象元数据查询、上传、创建目录以及删除对象和目录等接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:01
 */
@Slf4j
@Validated
@RestController
@RequestMapping(FileApiConstant.INTERNAL_STORAGE_BROWSER_PREFIX)
@Tag(name = "CloudStorageBrowserController", description = "云存储浏览")
@RequiredArgsConstructor
public class CloudStorageBrowserController {

    private final ICloudStorageBrowserService cloudStorageBrowserService;

    @GetMapping(FileApiConstant.INSTANCE_ID_BUCKET_EXISTS)
    @Operation(summary = "检查存储桶是否存在")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'检查存储桶是否存在,实例ID:['+#p0+']'")
    public Response bucketExists(@PathVariable("instanceId") String instanceId) {
        log.info("Checking bucket existence, instanceId={}", instanceId);
        return Response.success(cloudStorageBrowserService.bucketExists(instanceId));
    }

    @GetMapping(FileApiConstant.INSTANCE_ID_OBJECT_EXISTS)
    @Operation(summary = "检查对象是否存在")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'检查对象是否存在,实例ID:['+#p0+']'")
    public Response objectExists(@PathVariable("instanceId") String instanceId,

                                 @RequestParam("objectKey") String objectKey) {
        log.info("Checking object existence, instanceId={}", instanceId);
        return Response.success(cloudStorageBrowserService.objectExists(instanceId, objectKey));
    }

    @PostMapping(FileApiConstant.INSTANCE_ID_LIST)
    @Operation(summary = "查询对象列表")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'查询对象列表,实例ID:['+#p0+']'")
    public Response list(@PathVariable("instanceId") String instanceId,

                         @Valid @RequestBody(required = false) CloudStorageListDTO data) {
        log.info("Listing cloud storage objects, instanceId={}", instanceId);
        return Response.success(cloudStorageBrowserService.list(instanceId, data));
    }

    @GetMapping(FileApiConstant.INSTANCE_ID_STAT)
    @Operation(summary = "查询对象元数据")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.SELECT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'查询对象元数据,实例ID:['+#p0+']'")
    public Response stat(@PathVariable("instanceId") String instanceId,

                         @RequestParam("objectKey") String objectKey) {
        log.info("Fetching object metadata, instanceId={}", instanceId);
        return Response.success(cloudStorageBrowserService.stat(instanceId, objectKey));
    }

    /**
     * 将文件上传至指定实例的目标目录。
     *
     * @param instanceId 存储实例标识
     * @param data 上传目标参数
     * @param file 待上传文件
     * @return 上传结果
     */
    @PostMapping(FileApiConstant.INSTANCE_ID_UPLOAD)
    @Operation(summary = "上传对象")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'上传云存储对象,实例ID:['+#p0+']'")
    public Response upload(@PathVariable("instanceId") String instanceId,

                           @Valid @ModelAttribute CloudStorageUploadDTO data,
                           @RequestPart("file") MultipartFile file) {
        log.info("Uploading cloud storage object, instanceId={}", instanceId);
        return Response.success(cloudStorageBrowserService.upload(instanceId, data.getTargetPath(), file));
    }

    /**
     * 在指定存储实例中创建目录。
     *
     * @param instanceId 存储实例标识
     * @param data 待创建目录的路径
     * @return 目录创建结果
     */
    @PostMapping(FileApiConstant.INSTANCE_ID_MKDIR)
    @Operation(summary = "创建目录")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'创建云存储目录,实例ID:['+#p0+']'")
    public Response createDirectory(@PathVariable("instanceId") String instanceId,

                                    @Valid @RequestBody CloudStorageCreateDirectoryDTO data) {
        log.info("Creating cloud storage directory, instanceId={}", instanceId);
        cloudStorageBrowserService.createDirectory(instanceId, data.getPath());
        return Response.success();
    }

    /**
     * 删除指定存储实例中的单个对象。
     *
     * @param instanceId 存储实例标识
     * @param data 待删除对象的键
     * @return 对象删除结果
     */
    @PostMapping(FileApiConstant.INSTANCE_ID_DELETE_OBJECT)
    @Operation(summary = "删除对象")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除云存储对象,实例ID:['+#p0+']'")
    public Response deleteObject(@PathVariable("instanceId") String instanceId,

                                 @Valid @RequestBody CloudStorageDeleteObjectDTO data) {
        log.info("Deleting cloud storage object, instanceId={}", instanceId);
        cloudStorageBrowserService.deleteObject(instanceId, data.getObjectKey());
        return Response.success();
    }

    /**
     * 删除指定存储实例中的目录。
     *
     * @param instanceId 存储实例标识
     * @param data 待删除目录的路径
     * @return 目录删除结果
     */
    @PostMapping(FileApiConstant.INSTANCE_ID_DELETE_DIRECTORY)
    @Operation(summary = "删除目录")
    @UserOperLog(moduleCode = UserLogEnum.Module.FILESERVICE, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除云存储目录,实例ID:['+#p0+']'")
    public Response deleteDirectory(@PathVariable("instanceId") String instanceId,

                                    @Valid @RequestBody CloudStorageDeleteDirectoryDTO data) {
        log.info("Deleting cloud storage directory, instanceId={}", instanceId);
        cloudStorageBrowserService.deleteDirectory(instanceId, data.getPath());
        return Response.success();
    }
}
