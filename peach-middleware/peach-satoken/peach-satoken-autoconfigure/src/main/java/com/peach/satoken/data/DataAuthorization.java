package com.peach.satoken.data;

import com.peach.common.exception.BusinessException;
import java.io.Serializable;
import java.util.List;

/**
 * 单个业务操作的完整有效路径集合；业务查询必须同时使用路径约束和自身业务规则。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 00:00
 */
public record DataAuthorization(String businessCode, String operationCode, List<AuthorizationPath> paths)
        implements Serializable {

    /**
     * 校验数据库记录的归属；没有完整允许路径时明确拒绝。
     * @param record 真实归属
     */
    public void requireRecord(RecordOwnership record) {
        if (paths == null || paths.stream().noneMatch(path -> path.allows(record))) {
            throw new BusinessException("Record is outside the authorized scope");
        }
    }

    /**
     * 仅在同时允许该记录的完整路径中合并字段许可。
     * @param record 真实归属
     * @param fieldCode 注册字段
     * @return DENY、MASK 或 FULL
     */
    public String fieldMode(RecordOwnership record, String fieldCode) {
        int best = 0;
        if (paths != null) {
            for (AuthorizationPath path : paths) {
                if (!path.allows(record) || path.fields() == null) {
                    continue;
                }
                for (FieldGrant field : path.fields()) {
                    if (fieldCode.equals(field.fieldCode())) {
                        best = Math.max(best, "FULL".equals(field.viewMode()) ? 2 : "MASK".equals(field.viewMode()) ? 1 : 0);
                    }
                }
            }
        }
        return best == 2 ? "FULL" : best == 1 ? "MASK" : "DENY";
    }

    /**
     * 字段编辑独立于读取，必须由同一完整路径允许。
     * @param record 原记录或新增目标归属
     * @param fieldCode 注册字段
     */
    public void requireEditable(RecordOwnership record, String fieldCode) {
        if (paths == null || paths.stream().filter(path -> path.allows(record))
                .noneMatch(path -> path.fields() != null && path.fields().stream()
                        .anyMatch(field -> fieldCode.equals(field.fieldCode()) && field.editable()))) {
            throw new BusinessException("Field editing permission is missing");
        }
    }
}
