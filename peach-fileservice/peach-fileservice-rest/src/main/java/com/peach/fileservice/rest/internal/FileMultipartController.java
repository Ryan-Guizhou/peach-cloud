package com.peach.fileservice.rest.internal;

import lombok.RequiredArgsConstructor;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.response.Response;
import com.peach.fileservice.common.FileApiConstant;
import com.peach.fileservice.dto.FileMultipartCompleteDTO;
import com.peach.fileservice.dto.FileMultipartInitDTO;
import com.peach.fileservice.dto.FileMultipartPartUrlDTO;
import com.peach.fileservice.service.IFileDomainService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * 文件分片上传初始化、分片 URL、完成与中止接口。
 * 该控制器只承载分片上传会话相关操作，路径仍保持在 {@code /file/internal/multipart/ 下的子路径}，
 * 便于与普通文件资源管理接口区分。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Validated
@RestController
@RequestMapping(FileApiConstant.INTERNAL_PREFIX + "/multipart")
@Tag(name = "文件分片上传接口", description = "文件分片上传初始化、分片 URL、完成与中止接口")
@RequiredArgsConstructor
public class FileMultipartController {

    private final IFileDomainService fileDomainService;

    @PostMapping("/init")
    @Operation(summary = "初始化分片上传")
    public Response initMultipart(@Valid @RequestBody FileMultipartInitDTO data) {
        return Response.success(fileDomainService.initMultipartUpload(data));
    }

    @PostMapping("/part-url")
    @Operation(summary = "获取分片上传地址")
    public Response partUrl(@Valid @RequestBody FileMultipartPartUrlDTO data) {
        return Response.success(fileDomainService.prepareMultipartPart(data));
    }

    @PostMapping("/complete")
    @Operation(summary = "完成分片上传")
    public Response completeMultipart(@Valid @RequestBody FileMultipartCompleteDTO data) {
        return Response.success(fileDomainService.completeMultipartUpload(data));
    }

    @PostMapping("/abort/{sessionId}")
    @Operation(summary = "中止分片上传")
    public Response abortMultipart(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) @PathVariable String sessionId) {
        fileDomainService.abortMultipartUpload(sessionId);
        return Response.success();
    }
}
