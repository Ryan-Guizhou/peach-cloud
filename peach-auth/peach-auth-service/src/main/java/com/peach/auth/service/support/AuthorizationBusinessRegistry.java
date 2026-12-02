package com.peach.auth.service.support;

import com.peach.common.exception.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Indexed;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 由代码声明真实业务操作与资源绑定；配置不能输入SQL、类名或任意表列。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Indexed
@Component
public class AuthorizationBusinessRegistry {
    private final Map<String, Map<String, List<String>>> operations;
    private final Map<String, Set<String>> fields = Map.of(
            "MEMBER", Set.of("WORK_MOBILE_PHONE", "WORK_EMAIL"),
            "TENANT_PROFILE", Set.of("CONTACT_PHONE", "CONTACT_EMAIL"));

    /**
     * 注册业务对象与固定操作资源的对应关系，并固化目录供授权计算使用。
     */
    public AuthorizationBusinessRegistry() {
        Map<String, Map<String, List<String>>> definitions = new LinkedHashMap<>();
        Map<String, List<String>> members = new LinkedHashMap<>(crud("/api/auth/member", "invite", "update", "status", "/selectById"));
        members.remove("DELETE");
        members.put("ADD", List.of("POST:/api/auth/member/invite", "POST:/api/auth/member/resend"));
        members.put("UPDATE", List.of("POST:/api/auth/member/update", "POST:/api/auth/member/status", "POST:/api/auth/member/organizations"));
        members.put("REVEAL", List.of("POST:/api/auth/member/reveal"));
        definitions.put("MEMBER", Map.copyOf(members));
        definitions.put("ORGANIZATION", crud("/api/auth/organization", "add", "update", "delById", "/selectById"));
        definitions.put("TENANT_PROFILE", Map.of("DETAIL", List.of("GET:/api/auth/tenant/profile/get"),
                "UPDATE", List.of("POST:/api/auth/tenant/profile/update", "POST:/api/auth/tenant/profile/organizationMode")));
        Map<String, List<String>> files = new LinkedHashMap<>();
        files.put("LIST", List.of("POST:/api/file/internal/pageList"));
        files.put("DETAIL", List.of("GET:/api/file/internal/{fileId}"));
        files.put("DELETE", List.of("DELETE:/api/file/internal/{fileId}"));
        files.put("UPLOAD", List.of("POST:/api/file/internal/upload", "POST:/api/file/internal/upload/check",
                "POST:/api/file/internal/multipart/init", "POST:/api/file/internal/multipart/part-url",
                "POST:/api/file/internal/multipart/complete", "POST:/api/file/internal/multipart/abort/{sessionId}"));
        files.put("DOWNLOAD", List.of("GET:/api/file/internal/{fileId}/url"));
        files.put("RESTORE", List.of("POST:/api/file/internal/{fileId}/restore"));
        definitions.put("FILE", Map.copyOf(files));
        Map<String, List<String>> notices = new LinkedHashMap<>(crud("/api/setting/notice", "save", "update", "delete", "/selectById/{id}"));
        notices.put("PUBLISH", List.of("POST:/api/setting/notice/publish"));
        notices.put("READ", List.of("POST:/api/setting/notice/read/{noticeCode}/{userId}"));
        notices.put("REVOKE", List.of("POST:/api/setting/notice/revoke/{id}"));
        definitions.put("NOTICE", Map.copyOf(notices));
        Map<String, List<String>> messages = new LinkedHashMap<>();
        messages.put("LIST", List.of("POST:/api/message/pageList", "GET:/api/message/query", "GET:/api/message/message", "GET:/api/message/announcement", "GET:/api/message/todo"));
        messages.put("READ", List.of("POST:/api/message/{messageId}/read", "POST:/api/message/read-all",
                "POST:/api/message/message/read-all", "POST:/api/message/announcement/read-all", "POST:/api/message/todo/read-all",
                "GET:/api/message/unread-count", "GET:/api/message/message/unread-count",
                "GET:/api/message/announcement/unread-count", "GET:/api/message/todo/unread-count"));
        messages.put("PUBLISH", List.of("POST:/api/message/external/publish", "POST:/api/message/external/publish/message",
                "POST:/api/message/external/publish/announcement", "POST:/api/message/external/publish/todo"));
        messages.put("REVOKE", List.of("POST:/api/message/external/revoke", "POST:/api/message/external/revoke/message",
                "POST:/api/message/external/revoke/announcement", "POST:/api/message/external/revoke/todo"));
        definitions.put("MESSAGE", Map.copyOf(messages));
        definitions.put("SITE_MESSAGE", Map.of("LIST", List.of("POST:/api/setting/notice/message/pageList"),
                "UPDATE", List.of("POST:/api/setting/notice/message/read/{id}")));
        definitions.put("DICT", crud("/api/setting/dict/type", "save", "update", "delete", "/selectById/{id}"));
        definitions.put("VALUE_SET", crud("/api/setting/valueSet", "save", "update", "delete", "/selectById/{id}"));
        definitions.put("LANGUAGE", crud("/api/setting/multiMessage/language", "save", "update", "delete", "/selectById/{id}"));
        this.operations = Map.copyOf(definitions);
    }

    /** 返回服务器注册的资源，不接受调用者任意指定API编码。 */
    public List<String> resources(String business, String operation) {
        Map<String, List<String>> object = operations.get(business);
        List<String> result = object == null ? null : object.get(operation);
        if (result == null) {
            throw new BusinessException("Business operation is not registered");
        }
        return result;
    }

    /** 返回可配置的实际敏感业务字段。 */
    public Set<String> fields(String business) {
        return fields.getOrDefault(business, Set.of());
    }

    /** 返回只读的操作目录，供授权界面选择。 */
    public Map<String, Map<String, List<String>>> operations() {
        return operations;
    }

    /**
     * 构造普通业务操作与固定 HTTP 方法、API 路径的映射。
     * @param prefix 业务接口前缀
     * @param add 新增操作路径段
     * @param update 更新操作路径段
     * @param delete 删除操作路径段
     * @param detail 详情操作路径后缀
     * @return 固定操作资源映射
     */
    private static Map<String, List<String>> crud(String prefix, String add, String update, String delete, String detail) {
        return Map.of("LIST", List.of("POST:" + prefix + "/pageList"),
                "DETAIL", List.of("GET:" + prefix + detail),
                "ADD", List.of("POST:" + prefix + "/" + add),
                "UPDATE", List.of("POST:" + prefix + "/" + update),
                "DELETE", List.of("DELETE:" + prefix + "/" + delete));
    }
}
