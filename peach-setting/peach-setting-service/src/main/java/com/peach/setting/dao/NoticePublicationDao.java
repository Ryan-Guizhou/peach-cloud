package com.peach.setting.dao;

import com.peach.common.annoation.MybatisDao;
import com.peach.setting.entity.NoticePublicationDO;
import com.peach.setting.vo.NoticePublicationVO;
import com.peach.setting.vo.NoticeRecipientVO;
import com.peach.setting.vo.NoticeVO;
import com.peach.setting.vo.SettingOptionVO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 公告发布、受众快照、幂等阅读与触达状态持久化。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/12 20:38
 */
@MybatisDao
public interface NoticePublicationDao {
    /**
     * 按发布机构锁定未删除草稿，供发布、撤回和编辑串行化。
     *
     * @param id 公告ID
     * @param orgId 服务端确认的发布机构
     * @return 匹配草稿，不存在时为空
     */
    NoticeVO lockNotice(@Param("id") String id, @Param("orgId") String orgId);
    /**
     * 查询当前用户拥有公告发布API授权的有效机构。
     *
     * @param userId 已认证用户ID
     * @return 可发布机构候选
     */
    List<SettingOptionVO> selectAuthorizedOrganizations(String userId);
    /**
     * 查询用户当前有效的机构绑定，不扩大为公告发布授权。
     *
     * @param userId 已认证用户ID
     * @return 机构候选
     */
    List<SettingOptionVO> selectBoundOrganizations(String userId);
    /**
     * 查询指定机构未删除角色，分页由调用方控制。
     *
     * @param orgId 已校验机构
     * @param keyword 名称检索词
     * @return 角色候选
     */
    List<SettingOptionVO> selectRoleOptions(@Param("orgId") String orgId, @Param("keyword") String keyword);
    /**
     * 查询指定机构有效用户，分页由调用方控制。
     *
     * @param orgId 已校验机构
     * @param keyword 名称检索词
     * @return 用户候选
     */
    List<SettingOptionVO> selectUserOptions(@Param("orgId") String orgId, @Param("keyword") String keyword);
    /**
     * 在发布事务内持久化不可变内容快照，唯一冲突由数据库拒绝。
     *
     * @param publication 待持久化发布版本
     */
    void insert(NoticePublicationDO publication);
    /**
     * 按已授权机构和角色冻结去重接收人，须与发布版本同事务写入。
     *
     * @param publicationId 发布ID
     * @param orgIds 已校验机构
     * @param roleCodes 角色过滤，空集合表示机构全员
     * @param creatorId 操作者ID
     */
    void insertRecipients(@Param("publicationId") String publicationId, @Param("orgIds") List<String> orgIds,
                          @Param("roleCodes") List<String> roleCodes, @Param("creatorId") String creatorId);
    /**
     * 查询未删除发布版本及阅读聚合，调用方负责管理或接收资格。
     *
     * @param id 发布ID
     * @return 发布视图，不存在时为空
     */
    NoticePublicationVO selectById(String id);
    /**
     * 锁定发布记录，使撤回和阅读条件更新串行化。
     *
     * @param id 发布ID
     * @return 锁定版本，不存在时为空
     */
    NoticePublicationVO lockPublication(String id);
    /**
     * 查询发布机构内的版本历史，按版本倒序排列。
     *
     * @param noticeId 公告ID
     * @param orgId 可信发布机构
     * @return 版本和统计列表
     */
    List<NoticePublicationVO> selectHistory(@Param("noticeId") String noticeId, @Param("orgId") String orgId);
    /**
     * 读取最新发布及统计，避免管理卡片反复加载整段版本历史。
     *
     * @param noticeId 公告ID
     * @param orgId 已认证发布机构
     * @return 最新版本，无发布时为空
     */
    NoticePublicationVO selectLatest(@Param("noticeId") String noticeId, @Param("orgId") String orgId);

    /**
     * 按公告批量读取最新发布及统计，避免管理列表逐条查询。
     *
     * @param noticeIds 公告ID集合
     * @param orgId 已认证发布机构
     * @return 每个公告的最新版本
     */
    List<NoticePublicationVO> selectLatestByNoticeIds(@Param("noticeIds") List<String> noticeIds, @Param("orgId") String orgId);
    /**
     * 查询当前用户和机构中仍有效且有接收资格的公告。
     *
     * @param userId 已认证用户ID
     * @param orgId 当前凭证机构
     * @param readFlag 可选阅读状态
     * @return 接收卡片列表
     */
    List<NoticePublicationVO> selectInbox(@Param("userId") String userId, @Param("orgId") String orgId,
                                        @Param("readFlag") Integer readFlag);
    /**
     * 同时核对发布状态、有效期、接收快照和当前有效机构绑定。
     *
     * @param publicationId 发布ID
     * @param userId 已认证用户ID
     * @param orgId 当前凭证机构
     * @return 有资格时为1，否则为0
     */
    int recipientExists(@Param("publicationId") String publicationId, @Param("userId") String userId, @Param("orgId") String orgId);
    /**
     * 按当前有效接收资格统计未读公告，不包含撤回和过期版本。
     *
     * @param userId 已认证用户ID
     * @param orgId 当前凭证机构
     * @return 未读数量
     */
    long countUnread(@Param("userId") String userId, @Param("orgId") String orgId);
    /**
     * 仅更新首次阅读时间；调用方先锁定发布并核对资格。
     *
     * @param publicationId 发布ID
     * @param userId 已认证用户ID
     * @param orgId 当前凭证机构
     * @return 本次首次阅读写入行数
     */
    int markRead(@Param("publicationId") String publicationId, @Param("userId") String userId, @Param("orgId") String orgId);
    /**
     * 将有效发布标为撤回，不删除内容与阅读历史。
     *
     * @param id 已锁定发布ID
     */
    void revoke(String id);
    /**
     * 查询接收和阅读明细，调用方先校验发布机构与统计权限。
     *
     * @param publicationId 发布ID
     * @param orgId 可选接收机构过滤
     * @return 接收明细列表
     */
    List<NoticeRecipientVO> selectRecipients(@Param("publicationId") String publicationId, @Param("orgId") String orgId);
    /**
     * 每次领取最多100条到达重试时间的发布或撤回提醒。
     *
     * @return 待触达记录；允许并发重复领取
     */
    List<NoticeRecipientVO> selectPendingDelivery();
    /**
     * 确认相应在线提醒已发布，保留独立撤回触达状态。
     *
     * @param publicationId 发布ID
     * @param orgId 接收机构
     * @param userId 接收用户
     * @param eventType 已发送事件类型
     */
    void markDelivered(@Param("publicationId") String publicationId, @Param("orgId") String orgId,
                       @Param("userId") String userId, @Param("eventType") String eventType);
    /**
     * 累计失败次数并延后重试时间，不删除待触达事实。
     *
     * @param publicationId 发布ID
     * @param orgId 接收机构
     * @param userId 接收用户
     */
    void markDeliveryFailure(@Param("publicationId") String publicationId, @Param("orgId") String orgId,
                             @Param("userId") String userId);
}
