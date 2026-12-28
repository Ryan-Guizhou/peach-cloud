package com.peach.scheduled.qo;

import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;

/**
 * 调度任务列表查询条件。
 * 分页偏移量在 Java 中计算并通过 MyBatis 参数绑定，禁止使用原始 SQL 字符串替换。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/29 17:42
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "调度任务列表查询条件")
public class SchedulerJobQO extends PageQuery implements Serializable {

    @Serial
    private static final long serialVersionUID = 1200964969271239489L;

    @Schema(description = "任务编码或任务名称模糊查询关键字")
    @Size(max = 256, message = ValidationMessageKey.KEYWORD_LENGTH)
    private String keyword;

    @Schema(description = "目标业务应用名称")
    private String applicationName;

    @Schema(description = "任务生命周期状态")
    private String state;

    /**
     * 获取经过边界修正后的 SQL 分页偏移量。
     *
     * @return 从 0 开始的分页偏移量
     */
    public long getOffset() {
        Integer pageNum = getPageNum();
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        return (safePageNum - 1L) * getSafePageSize();
    }

    /**
     * 获取经过边界修正后的每页数量。
     *
     * @return 1 到 100 之间的每页数量
     */
    public int getSafePageSize() {
        Integer pageSize = getPageSize();
        if (pageSize == null || pageSize < 1) {
            return 20;
        }
        return Math.min(pageSize, 100);
    }
}
