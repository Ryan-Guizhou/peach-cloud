package com.peach.setting.rest.internal;

import com.peach.common.constant.SettingApiConstant;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.group.IpWhitelistGroup;
import com.peach.setting.dto.IpWhitelistDTO;
import com.peach.setting.dto.IpWhitelistPolicyDTO;
import com.peach.setting.qo.IpWhitelistQO;
import com.peach.setting.service.IIpWhitelistService;
import com.peach.setting.service.impl.IpWhitelistPolicyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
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
 * IP白名单管理接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 00:00
 */
@Validated
@RestController
@RequestMapping(SettingApiConstant.IP_WHITELIST_PREFIX)
@Tag(name = "IP白名单管理接口", description = "IP白名单管理接口")
@RequiredArgsConstructor
public class IpWhitelistController {

    private final IIpWhitelistService ipWhitelistService;

    private final IpWhitelistPolicyService policyService;

    @GetMapping(SettingApiConstant.POLICY)
    public Response policy() {
        return Response.success(policyService.enabled());
    }

    @PostMapping(SettingApiConstant.POLICY)
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'Change gateway IP policy'")
    public Response configurePolicy(@Validated @RequestBody IpWhitelistPolicyDTO command) {
        policyService.configure(command.getEnabled());
        return Response.success();
    }

    @PostMapping(SettingApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询IP白名单")
    public Response pageList(@Valid @RequestBody IpWhitelistQO qo) {
        return Response.success(ipWhitelistService.pageList(qo));
    }

    @GetMapping(SettingApiConstant.SELECT_BY_ID_ID)
    @Operation(summary = "查询IP白名单详情")
    public Response selectById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @PathVariable String id) {
        return Response.success(ipWhitelistService.selectById(id));
    }

    @PostMapping(SettingApiConstant.SAVE)
    @Operation(summary = "新增IP白名单")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'新增IP白名单,IP:['+#p0.ipAddress+']'")
    public Response save(@Validated({IpWhitelistGroup.InsertGroup.class}) @RequestBody IpWhitelistDTO data) {
        ipWhitelistService.save(data);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.UPDATE)
    @Operation(summary = "更新IP白名单")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'更新IP白名单,ID:['+#p0.id+'],IP:['+#p0.ipAddress+']'")
    public Response update(@Validated({IpWhitelistGroup.UpdateGroup.class}) @RequestBody IpWhitelistDTO data) {
        ipWhitelistService.update(data);
        return Response.success();
    }

    @DeleteMapping(SettingApiConstant.DELETE)
    @Operation(summary = "删除IP白名单")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'删除IP白名单,ID集合数量:['+#p0.size()+']'")
    public Response delete(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(min = 1, max = 100, message = ValidationMessageKey.BATCH_COUNT)
            @RequestBody List<@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
                    @Size(max = 64, message = ValidationMessageKey.FIELD_LENGTH) String> ids) {
        ipWhitelistService.delete(ids);
        return Response.success();
    }

    @PostMapping(SettingApiConstant.WARM_UP)
    @Operation(summary = "预热IP白名单缓存")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'预热IP白名单缓存'")
    public Response warmUp() {
        ipWhitelistService.warmUpCache();
        return Response.success();
    }
}
