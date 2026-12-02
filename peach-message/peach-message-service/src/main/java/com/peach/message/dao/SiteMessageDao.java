package com.peach.message.dao;

import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.message.entity.SiteMessageDO;
import com.peach.message.qo.SiteMessageQO;
import com.peach.message.vo.SiteMessageVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 站内信数据访问接口。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/6/6 20:00
 * @Description 站内信数据访问接口
 */
@Indexed
@MybatisDao
public interface SiteMessageDao extends PeachDao<SiteMessageDO, SiteMessageVO> {

    /**
     * 撤销前在当前租户锁定来源记录的真实所有权，拒绝超出批次上限。
     * @param sourceType 消息来源业务类型
     * @param sourceCode 消息来源业务编码
     * @return 已锁定的同来源消息记录
     */
    List<SiteMessageVO> lockSource(@Param("sourceType") String sourceType, @Param("sourceCode") String sourceCode);

    /**
     * 核对当前真实租户的站内消息数据范围。
     * @param tenantId 目标真实租户业务ID
     * @return 目标租户范围内的记录数
     */
    long countForTenant(@Param("tenantId") String tenantId);

    /**
     * 统计指定租户中仍然有效的目标收件人账号。
     * @param tenantId 目标真实租户业务ID
     * @param users 待校验的收件人账号ID集合
     * @return 当前有效收件人数量
     */
    int countActiveReceivers(@Param("tenantId") String tenantId, @Param("users") List<String> users);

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
     * @return 未读数
     */
    Long countUnread(@Param("receiverId") String receiverId,
                     @Param("messageTypeList") List<String> messageTypeList,
                     @Param("messageType") String messageType);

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
     * @param modifyTime 修改时间
     */
    void readAllByReceiver(@Param("receiverId") String receiverId,
                           @Param("messageTypeList") List<String> messageTypeList,
                           @Param("messageType") String messageType,
                           @Param("modifyTime") String modifyTime);
}
