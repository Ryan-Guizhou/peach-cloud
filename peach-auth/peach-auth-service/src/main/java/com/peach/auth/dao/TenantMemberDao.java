package com.peach.auth.dao;

import com.peach.auth.vo.TenantOwnerInvitationVO;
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
}
