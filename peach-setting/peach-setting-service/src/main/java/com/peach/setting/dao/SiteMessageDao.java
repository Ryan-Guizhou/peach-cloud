package com.peach.setting.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.setting.entity.SiteMessageDO;
import com.peach.setting.qo.SiteMessageQO;
import com.peach.setting.vo.SiteMessageVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站内信数据访问接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:00
 */
@MybatisDao
public interface SiteMessageDao extends PeachDao<SiteMessageDO, SiteMessageVO> {

    /**
     * 根据查询参数对象查询站内信列表
     *
     * @param qo 站内信查询参数对象
     * @return 站内信视图对象列表
     */
    List<SiteMessageVO> selectByQO(SiteMessageQO qo);

    /**
     * 根据来源编码撤销站内信
     *
     * @param sourceCode 来源编码（如公告编码等）
     * @param orgId 当前机构 ID
     */
    void revokeBySourceCode(@Param("sourceCode") String sourceCode, @Param("orgId") String orgId);

    /**
     * 查询当前用户在当前机构内可读的已发送消息，不接受请求声明的接收人。
     *
     * @param id 消息ID
     * @param orgId 可信机构ID
     * @param receiverId 可信用户ID
     * @return 当前可读消息，不存在时为空
     */
    SiteMessageVO selectReadableById(@Param("id") String id, @Param("orgId") String orgId,
            @Param("receiverId") String receiverId);

    /**
     * 条件更新本人已发送消息，已读状态保持幂等。
     *
     * @param id 消息ID
     * @param orgId 可信机构ID
     * @param receiverId 可信用户ID
     * @return 首次阅读更新条数
     */
    int markReadInScope(@Param("id") String id, @Param("orgId") String orgId,
            @Param("receiverId") String receiverId);
}
