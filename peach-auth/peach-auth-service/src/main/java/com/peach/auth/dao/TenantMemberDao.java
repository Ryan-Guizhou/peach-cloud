package com.peach.auth.dao;

import com.peach.auth.vo.TenantOwnerInvitationVO;
import com.peach.auth.vo.MemberVO;
import com.peach.auth.vo.MemberInvitationDeliveryVO;
import com.peach.auth.qo.MemberQO;
import com.peach.auth.dto.MemberCommandDTO;
import com.peach.satoken.data.DataAuthorization;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 租户成员关系与管理员邀请专用访问契约，禁止直接以角色分配代替成员确认。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 17:30
 */
@Indexed
@MybatisDao
public interface TenantMemberDao {

    /** 仅任免受保护的租户管理员，不开放系统角色通用编辑。 */
    int appointAdministrator(@Param("tenantId") String tenantId, @Param("userId") String userId,
                             @Param("id") String id, @Param("actor") String actor, @Param("now") String now);

    /** 撤销本租户目标成员的全部受保护管理员分配。 */
    int revokeAdministrator(@Param("tenantId") String tenantId, @Param("userId") String userId,
                            @Param("actor") String actor, @Param("now") String now);

    /**
     * 在租户创建事务内持久化待接受管理员成员，不激活账号或分配角色。
     * @param id 主键
     * @param memberId 成员业务ID
     * @param tenantId 新租户ID
     * @param userId 已核验的现有账号ID
     * @param actorId 创建人ID
     * @param now 创建时间
     * @return 新增记录数
     */
    int insertPendingOwner(@Param("id") String id, @Param("memberId") String memberId,
                           @Param("tenantId") String tenantId, @Param("userId") String userId,
                           @Param("actorId") String actorId, @Param("now") String now);

    /**
     * 仅列出已完成技术根及内置角色初始化、等待该账号本人接受的邀请。
     * @param userId 通过本次凭证认证的账号ID
     * @return 可接受邀请，最多100条
     */
    List<TenantOwnerInvitationVO> selectReadyOwnerInvitations(@Param("userId") String userId);

    /**
     * 在租户锁内复核具体邀请是否仍可确认。
     * @param userId 已认证账号
     * @param tenantId 票据绑定的租户
     * @param memberId 票据绑定的成员业务ID
     * @param version 票据绑定的成员版本
     * @return 当前有效邀请或空
     */
    TenantOwnerInvitationVO selectReadyOwnerInvitation(@Param("userId") String userId,
                                                        @Param("tenantId") String tenantId,
                                                        @Param("memberId") String memberId,
                                                        @Param("version") Long version);

    /**
     * 仅本人确认后按成员版本激活待接受OWNER关系。
     * @param userId 已认证账号
     * @param tenantId 已锁定租户
     * @param memberId 成员业务ID
     * @param version 当前成员版本
     * @param now 确认时间
     * @return 更新记录数
     */
    int acceptOwner(@Param("userId") String userId, @Param("tenantId") String tenantId,
                    @Param("memberId") String memberId, @Param("version") Long version,
                    @Param("now") String now);

    /** 与COUNT使用相同的完整路径条件分页查询成员。 */
    List<MemberVO> selectMemberRows(@Param("tenantId") String tenantId, @Param("query") MemberQO query,
                                    @Param("authorization") DataAuthorization authorization);

    /** 在租户治理锁内锁定目标成员，禁止跨租户主键访问。 */
    MemberVO lockMember(@Param("tenantId") String tenantId, @Param("memberId") String memberId);

    /** 认证签发时取得当前真实租户成员ID，不把机构关系主键当作成员。 */
    MemberVO selectActiveMember(@Param("tenantId") String tenantId, @Param("userId") String userId);

    /** 登记普通成员邀请，唯一关系冲突不隐式恢复。 */
    int insertPendingMember(@Param("id") String id, @Param("memberId") String memberId,
                            @Param("tenantId") String tenantId, @Param("userId") String userId,
                            @Param("actor") String actor, @Param("now") String now);

    /** 已认证用户可确认的普通成员邀请，不包含客户业务数据。 */
    List<TenantOwnerInvitationVO> selectPendingMemberInvitations(@Param("userId") String userId);

    /** 本人确认邀请时版本CAS启用关系。 */
    int acceptMember(@Param("tenantId") String tenantId, @Param("memberId") String memberId,
                      @Param("userId") String userId, @Param("version") long version, @Param("now") String now);

    /** 统计仍有效的租户管理员，用于末位管理员保护。 */
    int countActiveAdministrators(@Param("tenantId") String tenantId, @Param("now") String now);

    /** 判断目标成员是否持有有效受保护管理员角色。 */
    int countMemberAdministrator(@Param("tenantId") String tenantId, @Param("userId") String userId,
                                  @Param("now") String now);

    /** 状态及版本CAS，不通过停用重置邀请或角色。 */
    int changeMemberStatus(@Param("tenantId") String tenantId, @Param("command") MemberCommandDTO command,
                            @Param("actor") String actor, @Param("now") String now);

    /** 专用工作联系方式更新，不更新全局用户账号。 */
    int updateWorkContacts(@Param("tenantId") String tenantId, @Param("command") MemberCommandDTO command,
                            @Param("mobile") String mobile, @Param("email") String email,
                            @Param("actor") String actor, @Param("now") String now);

    /** 仅推进成员版本，配合机构归属事务及并发检测。 */
    int advanceMemberVersion(@Param("tenantId") String tenantId, @Param("memberId") String memberId,
                              @Param("version") long version, @Param("actor") String actor, @Param("now") String now);

    /** 查询当前成员的真实有效机构归属。 */
    List<String> selectMemberOrganizations(@Param("tenantId") String tenantId, @Param("userId") String userId);

    /** 校验所有目标为本租户有效业务机构，技术根不作为业务归属。 */
    int countAssignableOrganizations(@Param("tenantId") String tenantId, @Param("orgIds") List<String> orgIds);

    /** 有界读取待投递或租约过期的邀请，不读取密码。 */
    List<MemberInvitationDeliveryVO> invitationDeliveries(@Param("now") String now);

    /** 按成员版本认领通知，避免重复调度同时发信。 */
    int claimInvitationDelivery(@Param("row") MemberInvitationDeliveryVO row,
                                @Param("now") String now, @Param("lease") String lease);

    /** 投递结果不能覆盖成员接受邀请后的新版本。 */
    int finishInvitationDelivery(@Param("row") MemberInvitationDeliveryVO row,
                                 @Param("state") String state, @Param("now") String now,
                                 @Param("next") String next);

    /** 显式重发仍待本人接受的邀请，不恢复停用成员。 */
    int resendInvitation(@Param("tenantId") String tenantId, @Param("memberId") String memberId,
                          @Param("version") long version, @Param("actor") String actor,
                          @Param("now") String now);
}
