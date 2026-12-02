package com.peach.fileservice.rest.internal;

import com.peach.common.response.Response;
import com.peach.fileservice.service.impl.IdentityAvatarService;
import com.peach.satoken.internal.TrustedServiceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 本人头像及受限后台回收入口，不接受租户归属。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
@RestController
@RequiredArgsConstructor
public class IdentityAvatarController {

    private final IdentityAvatarService service;

    @PostMapping({"/file/profile/avatar/upload", "/fileservice/external/profile/avatar/upload"})
    public Response upload(@RequestPart("file") MultipartFile file) {
        return Response.success(service.upload(file));
    }

    @GetMapping({"/file/profile/avatar/url", "/fileservice/external/profile/avatar/url"})
    public Response url(@RequestParam String fileId) {
        return Response.success(service.url(fileId));
    }

    @DeleteMapping({"/file/profile/avatar/delete", "/fileservice/external/profile/avatar/delete"})
    public Response delete(@RequestParam String fileId) {
        service.delete(fileId);
        return Response.success();
    }

    @PostMapping({"/file/internal/identity/avatar/cleanup", "/fileservice/external/internal/identity/avatar/cleanup"})
    public Response cleanup(@RequestParam String fileId, @RequestParam String userId) {
        TrustedServiceContext.requireAction("identity.avatar.cleanup", userId);
        service.deleteOwned(fileId, userId);
        return Response.success();
    }
}
