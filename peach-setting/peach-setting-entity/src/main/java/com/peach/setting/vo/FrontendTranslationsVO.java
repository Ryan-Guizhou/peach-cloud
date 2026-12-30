package com.peach.setting.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 可公开的前端语言资源，不包含后端资源或公告正文。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:44
 */
@Data
@Schema(description = "前端公共语言资源")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FrontendTranslationsVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 493183671649802751L;

    @Schema(description = "默认语言")
    private String defaultLocale;

    @Schema(description = "启用语言")
    private List<String> locales;

    @Schema(description = "按语言编码索引的显示名称")
    private Map<String, String> languageNames;

    @Schema(description = "按语言组织的前端资源")
    private Map<String, Map<String, String>> resources;
}
