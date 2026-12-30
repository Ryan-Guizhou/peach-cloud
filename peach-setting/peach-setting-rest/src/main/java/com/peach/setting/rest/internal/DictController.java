package com.peach.setting.rest.internal;

import com.peach.common.constant.SettingApiConstant;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.DictItemDTO;
import com.peach.setting.dto.DictTypeDTO;
import com.peach.setting.group.DictItemGroup;
import com.peach.setting.group.DictTypeGroup;
import com.peach.setting.qo.DictItemQO;
import com.peach.setting.qo.DictTypeQO;
import com.peach.setting.service.IDictService;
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
 * 字典管理接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/29 20:51
 */
@Slf4j
@Validated
@RestController
@RequestMapping(SettingApiConstant.DICT_PREFIX)
@Tag(name = "字典管理接口", description = "字典管理接口")
@RequiredArgsConstructor
public class DictController {

    private final IDictService dictService;

    @PostMapping(SettingApiConstant.TYPE_PAGE_LIST)
    @Operation(summary = "分页查询字典类型")
    public Response typePageList(@Valid @RequestBody DictTypeQO qo) {
        return Response.success(dictService.typePageList(qo));
    }

    @GetMapping(SettingApiConstant.TYPE_SELECT_BY_ID_ID)
    @Operation(summary = "查询字典类型详情")
    public Response typeSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String id) {
        return Response.success(dictService.typeSelectById(id));
    }

    @PostMapping(SettingApiConstant.TYPE_SAVE)
    @Operation(summary = "新增字典类型")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增字典类型:['+#p0+']'")
    public Response saveType(@Validated({DictTypeGroup.InsertGroup.class}) @RequestBody DictTypeDTO data) {
        dictService.saveType(data);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.TYPE_UPDATE)
    @Operation(summary = "更新字典类型")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'更新字典类型:['+#p0+']'")
    public Response updateType(@Validated({DictTypeGroup.UpdateGroup.class}) @RequestBody DictTypeDTO data) {
        dictService.updateType(data);
        return Response.success();
    }

    @DeleteMapping(SettingApiConstant.TYPE_DELETE)
    @Operation(summary = "删除字典类型")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除字典类型,字典类型ID集合:['+#p0+']'")
    public Response deleteType(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            @RequestBody List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids) {
        dictService.deleteType(ids);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.ITEM_PAGE_LIST)
    @Operation(summary = "分页查询字典项")
    public Response itemPageList(@Valid @RequestBody DictItemQO qo) {
        return Response.success(dictService.itemPageList(qo));
    }

    @GetMapping(SettingApiConstant.ITEM_SELECT_BY_ID_ID)
    @Operation(summary = "查询字典项详情")
    public Response itemSelectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String id) {
        return Response.success(dictService.itemSelectById(id));
    }

    @GetMapping(SettingApiConstant.ITEM_LIST_DICT_CODE)
    @Operation(summary = "根据字典编码查询字典项列表")
    public Response itemList(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String dictCode) {
        return Response.success(dictService.itemListByDictCode(dictCode));
    }

    @PostMapping(SettingApiConstant.ITEM_SAVE)
    @Operation(summary = "新增字典项")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增字典项:['+#p0+']'")
    public Response saveItem(@Validated({DictItemGroup.InsertGroup.class}) @RequestBody DictItemDTO data) {
        dictService.saveItem(data);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.ITEM_UPDATE)
    @Operation(summary = "更新字典项")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'更新字典项:['+#p0+']'")
    public Response updateItem(@Validated({DictItemGroup.UpdateGroup.class}) @RequestBody DictItemDTO data) {
        dictService.updateItem(data);
        return Response.success();
    }

    @DeleteMapping(SettingApiConstant.ITEM_DELETE)
    @Operation(summary = "删除字典项")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.ERROR, optContent = "'删除字典项,字典项ID集合:['+#p0+']'")
    public Response deleteItem(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            @RequestBody List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids) {
        dictService.deleteItem(ids);
        return Response.success();
    }
}
