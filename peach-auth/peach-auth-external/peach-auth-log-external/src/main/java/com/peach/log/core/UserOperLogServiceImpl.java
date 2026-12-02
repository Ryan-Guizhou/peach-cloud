package com.peach.log.core;

import com.peach.satoken.support.ButtonPermissionService;

import com.github.pagehelper.page.PageMethod;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.BeanUtils;
import com.peach.satoken.context.SecurityContextHolder;
import com.peach.common.exception.BusinessException;
import com.peach.common.util.ThrowUtil;

import com.peach.log.dao.UserOperLogDao;
import com.peach.log.entity.UserOperLogDO;
import com.peach.log.qo.UserOperLogQO;
import com.peach.log.vo.UserOperLogVO;
import com.peach.common.util.PeachCollectionUtil;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 用户操作日志服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/18 18:59
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class UserOperLogServiceImpl implements IUserOperLogService {


    private final UserOperLogDao userOperLogDao;

    private final ButtonPermissionService permissions;

    private final SqlSessionFactory sqlSessionFactory;

    @Override
    public PageInfo<UserOperLogVO> pageList(UserOperLogQO userOperLogQO) {
        return PageMethod.startPage(userOperLogQO.getPageNum(), userOperLogQO.getPageSize())
                .doSelectPageInfo(() -> userOperLogDao.select(buildQuery(userOperLogQO)));
    }

    @Override
    public void insert(UserOperLogVO userOperLogVO) {
        UserOperLogDO userOperLogDO = copy(userOperLogVO);
        userOperLogDao.insert(userOperLogDO);
    }

    @Override
    public void batchInsert(List<UserOperLogVO> userOperLogVOList) {
        if (PeachCollectionUtil.isEmpty(userOperLogVOList)) {
            return;
        }

        try (SqlSession sqlSession = sqlSessionFactory.openSession(ExecutorType.BATCH)) {
            UserOperLogDao mapper = sqlSession.getMapper(UserOperLogDao.class);

            for (UserOperLogVO vo : userOperLogVOList) {
                UserOperLogDO entity = copy(vo);
                mapper.insert(entity);
            }

            sqlSession.commit();
        } catch (Exception e) {
            log.error("Batch insertion of user operation logs failed, errorType={}", e.getClass().getSimpleName());
            throw e; // 让上层感知失败
        }
    }

    /**
     * 从可信登录上下文限定日志查询范围，客户端条件只用于范围内筛选。
     * @param userOperLogQO 可选的操作类型、目标与结果筛选条件
     * @return 包含当前租户机构的查询对象
     */
    private UserOperLogDO buildQuery(UserOperLogQO userOperLogQO) {
        UserOperLogDO userOperLogDO = new UserOperLogDO();
        var actor = SecurityContextHolder.get();
        ThrowUtil.throwIf(actor == null || !permissions.has("userOperLog:view"),
                () -> new BusinessException("Login context is missing"));
        userOperLogDO.setTenantId(actor.getTenantId());
        userOperLogDO.setOrgId(actor.getOrgId());
        userOperLogDO.setActorDomain(actor.getAuthDomain());

        if (userOperLogQO == null) {
            return userOperLogDO;
        }
        userOperLogDO.setOptTypeCode(userOperLogQO.getOptTypeCode());
        userOperLogDO.setModuleCode(userOperLogQO.getModuleCode());
        userOperLogDO.setCreatorCode(userOperLogQO.getCreatorCode());
        userOperLogDO.setOptLevel(userOperLogQO.getOptLevel());
        userOperLogDO.setIsSuccess(userOperLogQO.getIsSuccess());
        userOperLogDO.setRequestUri(userOperLogQO.getRequestUri());
        userOperLogDO.setRequestMethod(userOperLogQO.getRequestMethod());
        return userOperLogDO;
    }

    /**
     * 将待持久化的操作记录拷贝为独立 DO，供单条和批量写入复用。
     * @param source 已生成白名单内容的操作记录
     * @return 独立的持久化对象
     */
    private static UserOperLogDO copy(UserOperLogVO source) {
        UserOperLogDO result = new UserOperLogDO();
        BeanUtils.copyProperties(source, result);
        return result;
    }
}
