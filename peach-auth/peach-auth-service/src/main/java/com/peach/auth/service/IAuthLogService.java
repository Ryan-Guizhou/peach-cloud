package com.peach.auth.service;

import com.github.pagehelper.PageInfo;
import com.peach.auth.entity.AuthLogDO;
import com.peach.auth.qo.AuthLogQO;
import com.peach.auth.vo.AuthLogVO;
import com.peach.common.constant.ValidationMessageKey;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * 认证日志的检索契约，只读已落库的登录与授权审计记录。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/17 18:25
 */
public interface IAuthLogService {

    /**
     * 分页查询授权变更记录。
     *
     * @param authLogQO 授权日志条件
     * @return 审计记录分页数据
     */
    PageInfo<AuthLogVO> pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid AuthLogQO authLogQO);

    /**
     * 记录本次授权操作。
     *
     * @param authLogDO 授权日志记录
     */
    void saveLog(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) AuthLogDO authLogDO);
}
