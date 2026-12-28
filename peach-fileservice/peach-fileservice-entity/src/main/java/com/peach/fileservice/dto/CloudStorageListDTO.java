package com.peach.fileservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import java.io.Serial;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import com.peach.common.constant.ValidationMessageKey;

/**
 * 云存储浏览器列表请求参数。
 * 用于前端向服务端发起文件/目录列表查询的请求数据传输对象
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 * @date 2026-07-09
 */
@Data
@Schema(description = "云存储浏览器列表请求参数")
public class CloudStorageListDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = -8552886072345481486L;

    @Schema(description = "相对桶根目录的路径，留空表示根目录，目录名以斜杠结尾")
    private String path;

    @Schema(description = "是否递归列出子目录内容，关闭时只返回当前目录的直接子项")
    private Boolean recursive;

    @Schema(description = "本页最多返回的对象数")
    @Min(value = 1, message = ValidationMessageKey.LIST_LIMIT)
    @Max(value = 1000, message = ValidationMessageKey.LIST_LIMIT)
    private Integer maxKeys;

    @Schema(description = "首次请求省略，继续查询时传入上页返回的 nextContinuationToken")
    @Size(max = 4096, message = ValidationMessageKey.FIELD_LENGTH)
    private String continuationToken;
}
