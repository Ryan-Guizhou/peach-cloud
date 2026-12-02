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

    /**
     * 按完整角色授权路径及查询条件读取业务记录，不扩大数据范围。
     * @param query 含业务查询条件及服务端确定范围的请求
     * @param authorization 由完整角色路径计算的数据访问许可
     * @return 满足完整授权路径条件的业务记录
     */
    List<NoticeVO> selectAuthorized(@Param("q") NoticeQO query, @Param("auth") DataAuthorization authorization);

    /**
     * 读取当前租户公告，写入时持有行锁。
     * @param tenantId 目标真实租户业务ID
     * @param id 目标记录业务标识或待写入记录主键
     * @param lock 是否对读取记录加行锁
     * @return 符合租户及记录ID的公告，不存在时为空
     */
    NoticeVO selectScoped(@Param("tenantId") String tenantId, @Param("id") String id, @Param("lock") boolean lock);

    /**
     * 公告阅读在公告行锁下确认真实归属，旧编码冲突不得任选一条。
     * @param tenantId 目标真实租户业务ID
     * @param noticeCode 公告业务编码
     * @return 同租户内匹配业务编码的已锁定公告
     */
    List<NoticeVO> lockByCode(@Param("tenantId") String tenantId, @Param("code") String noticeCode);

    /**
     * 按真实租户和机构标识读取有效机构路径。
     * @param tenantId 目标真实租户业务ID
     * @param orgId 目标组织机构业务ID
     * @return 已核验的业务机构路径，不存在时为空
     */
    String organizationPath(@Param("tenantId") String tenantId, @Param("orgId") String orgId);

    /**
     * 收件人须在同租户且满足公告明确的机构受众。
     * @param tenantId 目标真实租户业务ID
     * @param orgId 目标组织机构业务ID
     * @param userIds 待验证的收件人账号ID集合
     * @return 满足租户和机构受众限制的有效收件人数量
     */
    int countActiveRecipients(@Param("tenantId") String tenantId, @Param("orgId") String orgId, @Param("users") List<String> userIds);

    /**
     * 在公告行锁下幂等记录阅读。
     * @param notice 已锁定并校验归属的公告投影
     * @param userId 目标账号业务ID
     * @param id 目标记录业务标识或待写入记录主键
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int recordRead(@Param("row") NoticeVO notice, @Param("userId") String userId,
                   @Param("id") String id, @Param("now") String now);

    /**
     * 原子更新同一租户单条公告的阅读计数。
     * @param id 目标记录业务标识或待写入记录主键
     * @param tenantId 目标真实租户业务ID
     * @return 实际受影响的记录行数
     */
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
