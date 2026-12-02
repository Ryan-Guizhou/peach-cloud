package com.peach.setting.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.setting.entity.NoticeDO;
import com.peach.setting.qo.NoticeQO;
import com.peach.setting.vo.NoticeVO;
import com.peach.satoken.data.DataAuthorization;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 公告数据访问接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:00
 * @Description 公告数据访问接口
 */
@Indexed
@MybatisDao
public interface NoticeDao extends PeachDao<NoticeDO, NoticeVO> {

    /** 查询与COUNT使用相同的完整角色路径约束。 */
    List<NoticeVO> selectAuthorized(@Param("q") NoticeQO query, @Param("auth") DataAuthorization authorization);

    /** 读取当前租户公告，写入时持有行锁。 */
    NoticeVO selectScoped(@Param("tenantId") String tenantId, @Param("id") String id, @Param("lock") boolean lock);

    /** 公告阅读在公告行锁下确认真实归属，旧编码冲突不得任选一条。 */
    List<NoticeVO> lockByCode(@Param("tenantId") String tenantId, @Param("code") String noticeCode);

    /** 返回已核验的机构路径。 */
    String organizationPath(@Param("tenantId") String tenantId, @Param("orgId") String orgId);

    /** 收件人须在同租户且满足公告明确的机构受众。 */
    int countActiveRecipients(@Param("tenantId") String tenantId, @Param("orgId") String orgId, @Param("users") List<String> userIds);

    /** 在公告行锁下幂等记录阅读。 */
    int recordRead(@Param("row") NoticeVO notice, @Param("userId") String userId,
                   @Param("id") String id, @Param("now") String now);

    /** 原子更新同一租户单条公告的阅读计数。 */
    int incrementReadById(@Param("id") String id, @Param("tenantId") String tenantId);

    /**
     * 根据查询参数对象查询公告列表
     *
     * @param qo 公告查询参数对象
     * @return 公告视图对象列表
     */
    List<NoticeVO> selectByQO(NoticeQO qo);

    NoticeVO selectByNoticeCode(@Param("noticeCode") String noticeCode);

    /**
     * 增加公告的阅读次数
     *
     * @param noticeCode 公告编码
     * @param count      增加的阅读次数
     */
    void increaseReadCount(@Param("noticeCode") String noticeCode, @Param("count") Integer count);
}
