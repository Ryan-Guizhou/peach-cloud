package com.peach.auth.rest.internal;

import com.peach.common.constant.PubCommonConst;
import com.peach.common.constant.AuthApiConstant;
import jakarta.validation.Valid;
import com.peach.satoken.web.PlatformResponseLocalizer;
import jakarta.servlet.http.HttpServletRequest;
import java.util.function.UnaryOperator;
import lombok.RequiredArgsConstructor;

import com.github.pagehelper.PageInfo;
import com.peach.log.core.IUserOperLogService;
import com.peach.log.qo.UserOperLogQO;
import com.peach.log.vo.UserOperLogVO;
import com.peach.common.response.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/12 22:55
 */
@Slf4j
@Validated
@RestController
@RequestMapping(AuthApiConstant.OPER_LOG_PREFIX)
@Tag(name = "UserOperLogController", description = "操作日志")
@RequiredArgsConstructor
public class UserOperLogController {

    private final IUserOperLogService userOperLogService;
    private final PlatformResponseLocalizer localizer;

    @PostMapping(AuthApiConstant.PAGE_LIST)
    @Operation(summary = "分页查询操作日志")
    public Response pageList(@Valid @RequestBody UserOperLogQO userOperLogQO,
                             HttpServletRequest request) {
        PageInfo<UserOperLogVO> pageInfo = userOperLogService.pageList(userOperLogQO);
        UnaryOperator<String> translate = localizer.labels(request.getHeader(PubCommonConst.HEADER_ACCEPT_LANGUAGE));
        for (UserOperLogVO entry : pageInfo.getList()) {
            entry.setOptContent(localizeContent(entry.getOptContent(), translate));
            entry.setErrorMsg(translate.apply(entry.getErrorMsg()));
        }
        return Response.success(pageInfo);
    }

    /** 只翻译固定标签，保留审计目标标识及未知历史内容。 */
    private String localizeContent(String content, UnaryOperator<String> translate) {
        if (content == null) {
            return null;
        }
        int boundary = content.indexOf('（');
        String label = boundary < 0 ? content : content.substring(0, boundary);
        String suffix = content.substring(label.length());
        String source = label.startsWith("'") && label.endsWith("'") && label.length() > 1
                ? label.substring(1, label.length() - 1) : label;
        String text = translate.apply(source);
        if (text.equals(source) && source.equals(label)) {
            int colon = label.indexOf('：');
            if (colon < 0) {
                return content;
            }
            String module = label.substring(0, colon);
            String action = label.substring(colon + 1);
            String translatedModule = translate.apply(module);
            String translatedAction = translate.apply(action);
            if (module.equals(translatedModule) || action.equals(translatedAction)) {
                return content;
            }
            text = translatedModule + ": " + translatedAction;
        }
        return text + suffix;
    }
}
