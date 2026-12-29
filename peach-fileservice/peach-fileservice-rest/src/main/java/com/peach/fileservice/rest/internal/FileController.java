package com.peach.fileservice.rest.internal;

import lombok.RequiredArgsConstructor;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.response.Response;
import com.peach.fileservice.common.FileApiConstant;
import com.peach.fileservice.dto.FileUploadCheckDTO;
import com.peach.fileservice.qo.FileQueryQO;
import com.peach.fileservice.service.IFileDomainService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * 文件上传下载与文件记录管理接口。
 * 提供文件上传、下载、分片上传、文件管理等 RESTful API 接口。
 * 支持秒传检测、分片上传、逻辑删除、文件恢复等高级功能。
 * 接口路径前缀：{@code /file/internal/}
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/19 00:00
 */
@Validated
@RestController
@RequestMapping(FileApiConstant.INTERNAL_PREFIX)
@Tag(name = "文件领域接口", description = "文件上传下载与文件记录管理接口")
@RequiredArgsConstructor
public class FileController {

    private final IFileDomainService fileDomainService;


    @PostMapping("/upload/check")
    @Operation(summary = "文件上传预检查")
    public Response uploadCheck(@Valid @RequestBody FileUploadCheckDTO data) {
        return Response.success(fileDomainService.uploadCheck(data));
    }

    @PostMapping("/upload")
    @Operation(summary = "普通文件上传")
    public Response upload(@Valid @ModelAttribute FileUploadCheckDTO data,

                           @RequestPart("file") MultipartFile file) {
        return Response.success(fileDomainService.upload(data, file));
    }

    @GetMapping("/{fileId}")
    @Operation(summary = "查询文件详情")
    public Response selectByFileId(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String fileId) {
        return Response.success(fileDomainService.selectByFileId(fileId));
    }

    @GetMapping("/{fileId}/url")
    @Operation(summary = "获取文件下载地址")
    public Response getDownloadUrl(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String fileId) {
        return Response.success(fileDomainService.getDownloadUrl(fileId));
    }

    @PostMapping("/pageList")
    @Operation(summary = "分页查询业务文件")
    public Response pageList(@Valid @RequestBody FileQueryQO qo) {
        return Response.success(fileDomainService.pageList(qo));
    }

    @DeleteMapping("/{fileId}")
    @Operation(summary = "逻辑删除文件")
    public Response delete(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String fileId) {
        fileDomainService.logicalDelete(fileId);
        return Response.success();
    }

    @PostMapping("/{fileId}/restore")
    @Operation(summary = "恢复逻辑删除文件")
    public Response restore(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String fileId) {
        fileDomainService.restore(fileId);
        return Response.success();
    }

}
