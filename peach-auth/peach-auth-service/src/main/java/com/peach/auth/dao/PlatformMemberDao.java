package com.peach.auth.dao;

import com.peach.auth.vo.PlatformMemberVO;
import com.peach.auth.vo.RoleVO;
import com.peach.common.annoation.MybatisDao;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;

import java.util.List;

/**
 * 平台成员及受保护角色分配专用契约。任何查询均不依赖租户或机构作为平台身份。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 18:10
 */
@Indexed
@MybatisDao
public interface PlatformMemberDao {

    /**
     * 查找当前账号有效的受保护平台管理员身份。
     * @param userId 已认证全局用户ID
     * @param now 当前时间
     * @return 有效平台身份，不存在返回空
     */
    PlatformMemberVO selectSuperAdmin(@Param("userId") String userId, @Param("now") String now);

    /**
     * 锁定固定超管角色，使平台管理员任命及最后管理员保护串行。
     * @return 固定受保护角色
     */
    RoleVO lockSuperAdminRole();

    /**
     * 查询平台成员记录，包含历史停用记录。
     * @param userId 全局用户ID
     * @return 历史成员记录或空
     */
    PlatformMemberVO lockMember(@Param("userId") String userId);

    /**
     * 统计当前实际可认证的超管数量。
     * @param now 当前业务时间
     * @return 符合限定条件的记录数量
     */
    int countEnabledSuperAdmins(@Param("now") String now);

    /**
     * 统计全部平台成员历史记录，防止重新引导引发提权。
     * @return 符合限定条件的记录数量
     */
    int countAllMembers();

    /**
     * 按最小展示投影分页查询平台成员及状态。
     * @param keyword 账号或名称关键词
     * @return 平台成员列表
     */
    List<PlatformMemberVO> selectMembers(@Param("keyword") String keyword);

    /**
     * 登记显式任命的平台成员。
     * @param id 平台成员主键
     * @param userId 目标全局用户
     * @param actorId 操作者
     * @param now 当前时间
     * @return 新增行数
     */
    int insertMember(@Param("id") String id, @Param("userId") String userId,
                     @Param("actorId") String actorId, @Param("now") String now);

    /**
     * 分配固定平台超管角色，稳定业务ID为授权事实。
     * @param id 分配记录主键
     * @param roleId 受保护角色ID
     * @param userId 目标全局用户
     * @param actorId 操作者
     * @param now 当前时间
     * @return 影响行数
     */
    int assignSuperAdmin(@Param("id") String id, @Param("roleId") String roleId,
                         @Param("userId") String userId, @Param("actorId") String actorId,
                         @Param("now") String now);

    /**
     * 按成员版本启用或停用平台身份，不修改账号和租户成员。
     * @param id 平台成员主键
     * @param version 当前版本
     * @param status 目标状态
     * @param actorId 操作者
     * @param now 当前时间
     * @return 更新行数
     */
    int updateStatus(@Param("id") String id, @Param("version") Long version,
                     @Param("status") String status, @Param("actorId") String actorId,
                     @Param("now") String now);
}
