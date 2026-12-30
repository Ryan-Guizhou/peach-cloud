package com.peach.setting.rest.external;

import com.peach.common.constant.SettingApiConstant;
import cn.dev33.satoken.same.SaSameUtil;

import com.peach.common.response.Response;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.service.IValueSetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotBlank;

/**
 * 供可信业务服务读取公共值集；登录前配置读取不要求用户身份，但必须校验Same-Token。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/13 13:03
 */
@Validated
@RestController
@RequestMapping(SettingApiConstant.EXTERNAL_PREFIX + SettingApiConstant.VALUE_SET_SEGMENT)
@Tag(name = "ValueSetExternalController", description = "值集外部接口")
@RequiredArgsConstructor
public class ValueSetExternalController {

    private final IValueSetService valueSetService;

    @GetMapping(SettingApiConstant.ITEM_LIST_VALUE_SET_CODE)
    @Operation(summary = "根据值集编码查询值集项列表")
    public Response itemList(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String valueSetCode) {
        SaSameUtil.checkCurrentRequestToken();
        return Response.success(valueSetService.itemListByValueSetCode(valueSetCode));
    }
}
