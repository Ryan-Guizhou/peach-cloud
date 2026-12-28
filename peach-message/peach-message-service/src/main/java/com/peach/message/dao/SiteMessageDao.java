package com.peach.message.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.message.entity.SiteMessageDO;
import com.peach.message.qo.SiteMessageQO;
import com.peach.message.vo.SiteMessageVO;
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
     * 查询用户未读数
     *
     * @param receiverId 接收人ID
     * @param messageTypeList 分类允许的消息类型
     * @param messageType 可选具体消息类型
     * @return 未读数
     */
    Long countUnread(@Param("receiverId") String receiverId,

                     @Param("messageTypeList") List<String> messageTypeList,
                     @Param("messageType") String messageType);

    /**
     * 按可信机构统计接收人的未读消息。
     *
     * @param receiverId 接收用户
     * @param messageTypeList 分类允许的类型
     * @param messageType 可选具体类型
     * @param orgId 当前机构
     * @return 当前机构未读数
     */
    Long countUnreadInOrg(@Param("receiverId") String receiverId,
                          @Param("messageTypeList") List<String> messageTypeList,
                          @Param("messageType") String messageType, @Param("orgId") String orgId);

    /**
     * 根据来源编码撤销站内信
     *
     * @param sourceType 来源类型
     * @param sourceCode 来源编码
     */
    void revokeBySource(@Param("sourceType") String sourceType,

                        @Param("sourceCode") String sourceCode);

    /**
     * 标记用户全部站内信已读
     *
     * @param receiverId 接收人ID
     * @param messageTypeList 分类允许的消息类型
     * @param messageType 可选具体消息类型
     * @param modifyTime 修改时间
     */
    void readAllByReceiver(@Param("receiverId") String receiverId,

                           @Param("messageTypeList") List<String> messageTypeList,
                           @Param("messageType") String messageType,
                           @Param("modifyTime") String modifyTime);

    /**
     * 只在当前机构内批量标记接收人的有效消息。
     *
     * @param receiverId 接收用户
     * @param messageTypeList 分类允许的类型
     * @param messageType 可选具体类型
     * @param modifyTime 修改时间
     * @param orgId 当前机构
     */
    void readAllInOrg(@Param("receiverId") String receiverId,
                      @Param("messageTypeList") List<String> messageTypeList,
                      @Param("messageType") String messageType, @Param("modifyTime") String modifyTime,
                      @Param("orgId") String orgId);
}
