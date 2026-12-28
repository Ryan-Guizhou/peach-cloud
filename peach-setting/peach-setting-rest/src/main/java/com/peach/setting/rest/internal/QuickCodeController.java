package com.peach.setting.rest.internal;

import com.peach.common.PeachGroup;
import com.peach.common.response.Response;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.enums.UserLogEnum;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.setting.dto.LoginPolicyDTO;
import com.peach.setting.dto.QuickCodeDTO;
import com.peach.setting.qo.QuickCodeQO;
import com.peach.setting.service.IQuickCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/**
 * 平台业务参数管理，资源权限沿用值集功能的独立接口资源。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:41
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/setting/quickCode")
public class QuickCodeController {

    private final IQuickCodeService service;

    @GetMapping("/loginPolicy")
    public Response loginPolicy() {
        return Response.success(service.loginPolicy());
    }

    @PostMapping("/loginPolicy")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'Update login captcha policy'")
    public Response updateLoginPolicy(@Valid @RequestBody LoginPolicyDTO command) {
        service.updateLoginPolicy(command);
        return Response.success();
    }

    @PostMapping("/pageList")
    public Response pageList(@Valid @RequestBody QuickCodeQO query) {
        return Response.success(service.pageList(query));
    }

    @GetMapping("/selectById")
    public Response selectById(@RequestParam @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id) {
        return Response.success(service.selectById(id));
    }

    @PostMapping("/add")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.INSERT,
            optLevel = UserLogEnum.LogLevel.INFO, optContent = "'Create business parameter'")
    public Response add(@Validated(PeachGroup.InsertGroup.class) @RequestBody QuickCodeDTO command) {
        service.add(command);
        return Response.success();
    }

    @PostMapping("/update")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.UPDATE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'Update business parameter'")
    public Response update(@Validated(PeachGroup.UpdateGroup.class) @RequestBody QuickCodeDTO command) {
        service.update(command);
        return Response.success();
    }

    @DeleteMapping("/delById")
    @UserOperLog(moduleCode = UserLogEnum.Module.SETTING, optType = UserLogEnum.OptType.DELETE,
            optLevel = UserLogEnum.LogLevel.WARN, optContent = "'Delete business parameter'")
    public Response delById(@RequestParam @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id) {
        service.delById(id);
        return Response.success();
    }
}
