package com.peach.log.core;

import com.github.pagehelper.PageInfo;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.log.qo.UserOperLogQO;
import com.peach.log.vo.UserOperLogVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 用户操作审计记录的检索与导出契约。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 18:54
 */
public interface IUserOperLogService {

    /**
     * 分页检索用户操作审计记录。
     *
     * @param userOperLogQO 操作日志筛选条件
     * @return 操作日志分页数据
     */
    PageInfo<UserOperLogVO> pageList(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid UserOperLogQO userOperLogQO);

    /**
     * 保存单条用户操作日志。
     *
     * @param userOperLogVO 待写操作记录
     */
    void insert(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) UserOperLogVO userOperLogVO);

    /**
     * 批量写入收集的操作日志。
     *
     * @param userOperLogVOList 操作记录批次
     */
    void batchInsert(List<@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) UserOperLogVO> userOperLogVOList);
}
