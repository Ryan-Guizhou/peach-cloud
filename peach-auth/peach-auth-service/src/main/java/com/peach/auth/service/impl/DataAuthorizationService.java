package com.peach.auth.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.dao.AuthorizationDao;
import com.peach.auth.service.support.AuthorizationBusinessRegistry;
import com.peach.auth.vo.AuthorizationPathVO;
import com.peach.common.exception.BusinessException;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.satoken.context.UserContext;
import com.peach.satoken.data.AuthorizationPath;
import com.peach.satoken.data.DataAuthorization;
import com.peach.satoken.data.DataAuthorizationProvider;
import com.peach.satoken.data.FieldGrant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

/**
 * 逐角色分配现场编译记录与字段许可，未知业务、策略或身份均失败关闭。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class DataAuthorizationService implements DataAuthorizationProvider {
    private final AuthorizationDao dao;
    private final AuthorizationBusinessRegistry registry;
    private final ObjectMapper objectMapper;

    @Override
    public DataAuthorization authorize(String businessCode, String operationCode) {
        UserContext actor = SecurityContextHolder.get();
        if (actor == null || !"TENANT".equals(actor.getAuthDomain()) || actor.getUserId() == null
                || actor.getTenantId() == null) {
            throw new BusinessException("A tenant member session is required");
        }
        List<String> resources = registry.resources(businessCode, operationCode);
        List<AuthorizationPathVO> rows = dao.paths(actor, businessCode, operationCode, resources);
        if (rows == null || rows.isEmpty() || rows.size() > 1024) {
            throw new BusinessException("No complete authorization path is available");
        }
        List<AuthorizationPath> paths = new ArrayList<>();
        for (AuthorizationPathVO row : rows) {
            List<String> references = List.of();
            if ("CUSTOM".equals(row.getDataScope())) {
                if (!"ORG_SET".equals(row.getPolicyCode())) {
                    throw new BusinessException("Custom data policy is not registered");
                }
                try {
                    references = objectMapper.readValue(row.getPolicyConfig(), new TypeReference<List<String>>() { });
                } catch (Exception ex) {
                    throw new BusinessException("Custom policy configuration is invalid");
                }
                if (references.isEmpty() || references.size() > 100 || references.stream().distinct().count() != references.size()
                        || dao.countOrganizations(actor.getTenantId(), references) != references.size()) {
                    throw new BusinessException("Custom policy organization references are invalid");
                }
            }
            List<FieldGrant> fields = dao.fields(actor.getTenantId(), row.getRoleId(), businessCode, operationCode);
            if (fields == null) {
                fields = List.of();
            }
            fields = fields.stream().filter(field -> registry.fields(businessCode).contains(field.fieldCode())).toList();
            paths.add(new AuthorizationPath(row.getAssignmentId(), row.getRoleId(), row.getTenantId(), row.getUserId(),
                    row.getScopeType(), row.getScopeRef(), row.getAnchorPath(), row.getDataScope(), actor.getOrgId(),
                    row.getWorkOrgPath(), row.getPolicyCode(), List.copyOf(references), fields,
                    Integer.valueOf(1).equals(row.getCanDelegate()), row.getExpiresAt()));
        }
        return new DataAuthorization(businessCode, operationCode, List.copyOf(paths));
    }
}
