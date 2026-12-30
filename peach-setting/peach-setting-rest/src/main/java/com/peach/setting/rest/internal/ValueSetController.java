package com.peach.setting.rest.internal;

import com.peach.common.constant.SettingApiConstant;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.ValueSetDTO;
import com.peach.setting.dto.ValueSetItemDTO;
import com.peach.setting.group.ValueSetGroup;
import com.peach.setting.group.ValueSetItemGroup;
import com.peach.setting.qo.ValueSetItemQO;
import com.peach.setting.qo.ValueSetQO;
import com.peach.setting.qo.ValueSetResolveQO;
import com.peach.setting.service.IValueSetService;
import com.peach.setting.service.impl.ValueSetResolver;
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
 * 值集管理接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/29 20:51
 */
@Slf4j
@Validated
@RestController
@RequestMapping(SettingApiConstant.VALUE_SET_PREFIX)
@Tag(name = "值集管理接口", description = "值集管理接口")
@RequiredArgsConstructor
public class ValueSetController {

    private final ValueSetResolver resolver;

    private final IValueSetService valueSetService;

    @PostMapping(SettingApiConstant.RESOLVE)
    public Response resolve(@Validated @RequestBody ValueSetResolveQO query) {
        return Response.success(resolver.resolve(query));
    }

    @PostMapping(SettingApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询值集")
    public Response pageList(@Valid @RequestBody ValueSetQO qo) {
        return Response.success(valueSetService.pageList(qo));
    }

    @GetMapping(SettingApiConstant.SELECT_BY_ID_ID)
    @Operation(summary = "查询值集详情")
    public Response selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String id) {
        return Response.success(valueSetService.selectById(id));
    }

    @PostMapping(SettingApiConstant.SAVE)
    @Operation(summary = "新增值集")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增值集:['+#p0+']'")
    public Response save(@Validated({ValueSetGroup.InsertGroup.class}) @RequestBody ValueSetDTO data) {
        valueSetService.save(data);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.UPDATE)
    @Operation(summary = "更新值集")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'更新值集:['+#p0+']'")
    public Response update(@Validated({ValueSetGroup.UpdateGroup.class}) @RequestBody ValueSetDTO data) {
        valueSetService.update(data);
        return Response.success();
    }

    @DeleteMapping(SettingApiConstant.DELETE)
    @Operation(summary = "删除值集")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除值集,值集ID集合:['+#p0+']'")
    public Response delete(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            @RequestBody List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids) {
        valueSetService.delete(ids);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.ITEM_PAGE_LIST)
    @Operation(summary = "分页查询值集项")
    public Response itemPageList(@Valid @RequestBody ValueSetItemQO qo) {
        return Response.success(valueSetService.itemPageList(qo));
    }

    @GetMapping(SettingApiConstant.ITEM_SELECT_BY_ID_ID)
    @Operation(summary = "查询值集项详情")
    public Response itemSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String id) {
        return Response.success(valueSetService.itemSelectById(id));
    }

    @GetMapping(SettingApiConstant.ITEM_LIST_VALUE_SET_CODE)
    @Operation(summary = "根据值集编码查询值集项列表")
    public Response itemList(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String valueSetCode) {
        return Response.success(valueSetService.itemListByValueSetCode(valueSetCode));
    }

    @PostMapping(SettingApiConstant.ITEM_SAVE)
    @Operation(summary = "新增值集项")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增值集项:['+#p0+']'")
    public Response saveItem(@Validated({ValueSetItemGroup.InsertGroup.class}) @RequestBody ValueSetItemDTO data) {
        valueSetService.saveItem(data);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.ITEM_UPDATE)
    @Operation(summary = "更新值集项")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'更新值集项:['+#p0+']'")
    public Response updateItem(@Validated({ValueSetItemGroup.UpdateGroup.class}) @RequestBody ValueSetItemDTO data) {
        valueSetService.updateItem(data);
        return Response.success();
    }

    @DeleteMapping(SettingApiConstant.ITEM_DELETE)
    @Operation(summary = "删除值集项")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除值集项,值集项ID集合:['+#p0+']'")
    public Response deleteItem(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            @RequestBody List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids) {
        valueSetService.deleteItem(ids);
        return Response.success();
    }
}
