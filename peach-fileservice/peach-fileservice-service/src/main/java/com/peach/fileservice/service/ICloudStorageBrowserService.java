package com.peach.fileservice.service;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.fileservice.dto.CloudStorageListDTO;
import com.peach.fileservice.vo.CloudStorageObjectNodeVO;
import com.peach.fileservice.vo.CloudStorageObjectPageVO;
import com.peach.fileservice.vo.CloudStorageUploadVO;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 当前机构的存储对象浏览、上传与目录管理。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/7/9 00:01
 */
public interface ICloudStorageBrowserService {

    /**
     * 检查存储桶是否存在。
     *
     * @param instanceId 存储实例ID
     * @return true表示存在
     */
    boolean bucketExists(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId);

    /**
     * 检查对象是否存在。
     *
     * @param instanceId 存储实例ID
     * @param objectKey 对象Key
     * @return true表示存在
     */
    boolean objectExists(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String objectKey);

    /**
     * 查询对象列表。
     *
     * @param instanceId 存储实例ID
     * @param data 查询参数
     * @return 当前页对象、是否截断以及下一页续传令牌
     */
    CloudStorageObjectPageVO list(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId,
            @Valid CloudStorageListDTO data);

    /**
     * 查询对象元数据。
     *
     * @param instanceId 存储实例ID
     * @param objectKey 对象Key
     * @return 对象节点信息
     */
    CloudStorageObjectNodeVO stat(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String objectKey);

    /**
     * 上传云存储对象。
     *
     * @param instanceId 存储实例ID
     * @param targetPath 目标路径
     * @param file 上传文件
     * @return 上传结果
     */
    CloudStorageUploadVO upload(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId,
            String targetPath,
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) MultipartFile file);

    /**
     * 创建目录。
     *
     * @param instanceId 存储实例ID
     * @param path 目录路径
     */
    void createDirectory(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String path);

    /**
     * 删除对象。
     *
     * @param instanceId 存储实例ID
     * @param objectKey 对象Key
     */
    void deleteObject(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String objectKey);

    /**
     * 删除目录。
     *
     * @param instanceId 存储实例ID
     * @param path 目录路径
     */
    void deleteDirectory(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String instanceId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String path);
}
