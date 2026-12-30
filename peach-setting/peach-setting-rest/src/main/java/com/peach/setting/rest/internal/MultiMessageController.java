package com.peach.setting.rest.internal;

import com.peach.common.constant.SettingApiConstant;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.LanguageDTO;
import com.peach.setting.dto.MultiMessageDTO;
import com.peach.setting.group.LanguageGroup;
import com.peach.setting.group.MultiMessageGroup;
import com.peach.setting.qo.LanguageQO;
import com.peach.setting.qo.MulitMessageQO;
import com.peach.setting.service.IMultiMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 多语言管理接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/29 20:51
 */
@Slf4j
@Validated
@RestController
@RequestMapping(SettingApiConstant.MULTI_MESSAGE_PREFIX)
@Tag(name = "多语言管理接口", description = "多语言管理接口")
@RequiredArgsConstructor
public class MultiMessageController {

    private final IMultiMessageService i18nService;

    @PostMapping(SettingApiConstant.LANGUAGE_PAGE_LIST)
    @Operation(summary = "分页查询语言配置")
    public Response languagePageList(@Valid @RequestBody LanguageQO qo) {
        return Response.success(i18nService.languagePageList(qo));
    }

    @GetMapping(SettingApiConstant.LANGUAGE_SELECT_BY_ID_ID)
    @Operation(summary = "查询语言配置详情")
    public Response languageSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String id) {
        return Response.success(i18nService.languageSelectById(id));
    }

    @PostMapping(SettingApiConstant.LANGUAGE_SAVE)
    @Operation(summary = "新增语言配置")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增语言配置:['+#p0+']'")
    public Response saveLanguage(@Validated({LanguageGroup.InsertGroup.class}) @RequestBody LanguageDTO data) {
        i18nService.saveLanguage(data);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.LANGUAGE_UPDATE)
    @Operation(summary = "更新语言配置")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'更新语言配置:['+#p0+']'")
    public Response updateLanguage(@Validated({LanguageGroup.UpdateGroup.class}) @RequestBody LanguageDTO data) {
        i18nService.updateLanguage(data);
        return Response.success();
    }

    @DeleteMapping(SettingApiConstant.LANGUAGE_DELETE)
    @Operation(summary = "删除语言配置")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除语言配置,语言ID集合:['+#p0+']'")
    public Response deleteLanguage(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            @RequestBody List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids) {
        i18nService.deleteLanguage(ids);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.MESSAGE_PAGE_LIST)
    @Operation(summary = "分页查询多语言消息")
    public Response messagePageList(@Valid @RequestBody MulitMessageQO qo) {
        return Response.success(i18nService.messagePageList(qo));
    }

    @GetMapping(SettingApiConstant.MESSAGE_SELECT_BY_ID_ID)
    @Operation(summary = "查询多语言消息详情")
    public Response messageSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String id) {
        return Response.success(i18nService.messageSelectById(id));
    }

    @GetMapping(SettingApiConstant.MESSAGE_LIST_MESSAGE_KEY)
    @Operation(summary = "根据消息键查询翻译列表")
    public Response messageList(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String messageKey) {
        return Response.success(i18nService.messageListByKey(messageKey));
    }

    @PostMapping(SettingApiConstant.MESSAGE_SAVE)
    @Operation(summary = "新增多语言消息")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增多语言消息:['+#p0+']'")
    public Response saveMessage(@Validated({MultiMessageGroup.InsertGroup.class}) @RequestBody MultiMessageDTO data) {
        i18nService.saveMessage(data);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.MESSAGE_UPDATE)
    @Operation(summary = "更新多语言消息")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'更新多语言消息:['+#p0+']'")
    public Response updateMessage(@Validated({MultiMessageGroup.UpdateGroup.class}) @RequestBody MultiMessageDTO data) {
        i18nService.updateMessage(data);
        return Response.success();
    }

    @DeleteMapping(SettingApiConstant.MESSAGE_DELETE)
    @Operation(summary = "删除多语言消息")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除多语言消息,消息ID集合:['+#p0+']'")
    public Response deleteMessage(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            @RequestBody List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids) {
        i18nService.deleteMessage(ids);
        return Response.success();
    }
}
