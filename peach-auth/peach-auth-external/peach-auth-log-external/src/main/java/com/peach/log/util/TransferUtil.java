package com.peach.log.util;

import com.peach.common.response.Response;
import com.peach.common.response.StatusEnum;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.log.annoation.UserOperLog;
import com.peach.log.vo.UserOperLogVO;
import com.peach.satoken.context.SecurityContextHolder;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 采集可信身份与操作白名单，不执行请求对象SpEL，不保存完整请求、响应或异常消息。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/11/22 21:00
 */
public final class TransferUtil {

    private static final List<String> TARGET_FIELDS = List.of(
            "roleId", "roleCode", "routerId", "routerCode", "userId", "funcId", "funcCode", "resourceId");
    private static final Pattern TARGET_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
    private static final Pattern TARGET_EXPRESSION = Pattern.compile("#(p[0-9]{1,3})\\.([a-zA-Z]+)(?:\\(\\))?");

    private TransferUtil() {
    }

    /**
     * 保留既有调用签名，委托白名单采集。
     */
    public static UserOperLogVO transferToOperLog(MethodInvocation invocation, UserOperLog annotation, long elapsed, Response response) {
        return transferToOperLog(invocation, annotation, elapsed, response, null);
    }

    /**
     * 在请求线程捕获上下文，异步写入线程不再读取线程本地身份。
     */
    public static UserOperLogVO transferToOperLog(MethodInvocation invocation, UserOperLog annotation, long elapsed, Object result, Throwable failure) {
        var actor = SecurityContextHolder.get();
        if (actor == null || actor.getOrgId() == null) {
            return null;
        }

        var record = new UserOperLogVO();
        record.setId(UniqueIdFacade.generateUuid());
        record.setOrgId(actor.getOrgId());
        record.setCreatorCode(bound(actor.getUserCode(), 50));
        record.setCreatorName(bound(actor.getUserName() == null ? actor.getUserCode() : actor.getUserName(), 100));
        record.setModuleCode(annotation.moduleCode().getModuleCode());
        record.setOptTypeCode(annotation.optType().getOptTypeCode());
        record.setOptLevel(annotation.optLevel().getLogLevelCode());
        String label = annotation.optContent();
        // Legacy annotations often interpolate the complete DTO. Keep the static label only.
        if (label.contains("#")) {
            int start = label.indexOf('\'');
            int end = start < 0 ? -1 : label.indexOf('\'', start + 1);
            label = end > start ? label.substring(start + 1, end).split("[,，:：\\[]", 2)[0] : "";
        }
        if (label.isBlank()) {
            label = annotation.moduleCode().getModuleName() + "：" + annotation.optType().getOptTypeName();
        }

        List<String> targets = new ArrayList<>();
        var expression = TARGET_EXPRESSION.matcher(annotation.optContent());
        boolean hasTarget = expression.find();
        Object[] arguments = invocation.getArguments();
        if (arguments != null) {
            for (int index = 0; index < arguments.length; index++) {
                Object argument = arguments[index];
                if (argument == null) {
                    continue;
                }
                boolean selected = hasTarget && expression.group(1).equals("p" + index);
                if (selected && argument instanceof List<?> list && "size".equals(expression.group(2))) {
                    targets.add("count=" + list.size());
                    continue;
                }
                if (argument instanceof String value) {
                    String name = index < invocation.getMethod().getParameterCount()
                            ? invocation.getMethod().getParameters()[index].getName()
                            : "";
                    if (TARGET_FIELDS.contains(name) && TARGET_ID.matcher(value).matches()) {
                        targets.add(name + "=" + value);
                    }
                } else if (!(argument instanceof Map<?, ?>)) {
                    BeanWrapperImpl bean = new BeanWrapperImpl(argument);
                    for (String field : TARGET_FIELDS) {
                        if (!bean.isReadableProperty(field)) {
                            continue;
                        }
                        Object value = bean.getPropertyValue(field);
                        if (value instanceof String text && TARGET_ID.matcher(text).matches()) {
                            // SpEL 仅接收已校验的标识，原始请求、方法调用与翻译文案均不进入表达式。
                            if (selected && field.equals(expression.group(2))) {
                                String variable = expression.group(1);
                                String summary = SpelParse.create().setVariable(variable, Map.of(field, text))
                                        .parseExpression("'" + field + "=' + #" + variable + "['" + field + "']");
                                targets.add(summary);
                            } else {
                                targets.add(field + "=" + text);
                            }
                        }
                    }
                }
            }
        }

        record.setOptContent(bound(label + (targets.isEmpty() ? "" : "（" + String.join(", ", targets) + "）"), 4000));
        record.setCreateTime(DateUtil.nowTime());
        record.setExecutionTime(Math.max(0, elapsed));
        boolean successful = failure == null && (!(result instanceof Response response) || response.isSuccess());
        record.setIsSuccess(successful ? "Y" : "N");
        record.setErrorMsg(successful ? null : failureReason(result, failure));

        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            var request = attributes.getRequest();
            record.setRequestMethod(bound(request.getMethod(), 10));
            record.setRequestUri(bound(request.getRequestURI(), 500));
            record.setPrivateIp(bound(request.getRemoteAddr(), 50));
            record.setPublicIp(bound(request.getRemoteAddr(), 50));
        }
        return record;
    }

    /**
     * 审计仅记录异常类型或标准状态，不保存可能包含敏感信息的原始消息。
     */
    private static String failureReason(Object result, Throwable failure) {
        if (failure instanceof IllegalArgumentException invalid) {
            String key = invalid.getMessage();
            if (key != null && key.startsWith("validation.file.")) {
                return "UPLOAD_REJECTED";
            }
            if (key != null && key.startsWith("validation.storage.")) {
                return "STORAGE_REJECTED";
            }
            return StatusEnum.PARAM_ERROR.name();
        }
        if (failure != null) {
            return failure.getClass().getSimpleName();
        }
        if (result instanceof Response response) {
            for (StatusEnum status : StatusEnum.values()) {
                if (status != StatusEnum.SUCCESS && status.getCode().equals(response.getCode())) {
                    return status.name();
                }
            }
        }
        return StatusEnum.BUSINESS_FAIL_CODE.name();
    }

    /**
     * 将文本长度限制在指定范围内。
     *
     * @param value 待处理的值
     * @param length 长度限制
     * @return 长度受限的文本
     */
    private static String bound(String value, int length) {
        if (value == null) {
            return null;
        }
        String clean = value.replaceAll("[\\p{Cntrl}]", "");
        return clean.substring(0, Math.min(clean.length(), length));
    }
}
