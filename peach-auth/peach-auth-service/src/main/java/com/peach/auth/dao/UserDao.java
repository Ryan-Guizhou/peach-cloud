package com.peach.auth.dao;

import com.peach.auth.vo.UserVO;
import com.peach.auth.vo.AccountSecurityVO;
import com.peach.auth.vo.UserCredentialVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.UserDO;
import com.peach.auth.qo.UserQO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Indexed;


import java.util.List;

/**
 * 用户数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 15:52
 */
@Indexed
@MybatisDao
public interface UserDao extends PeachDao<UserDO, UserVO> {

    /**
     * 仅按全局账号查询当前有效的本地认证凭证，不将请求密码作为 SQL 条件。
     * @param username 全局登录账号
     * @param now 当前业务时间
     * @return 专用凭证投影；账号不存在或不可用时返回 null
     */
    UserCredentialVO selectLoginCredential(@Param("username") String username, @Param("now") String now);

    /**
     * 查找可接受租户邀请的现有本地账号；不读取密码字段。
     * @param username 已存在的全局登录账号
     * @param now 当前业务时间
     * @return 有效账号业务ID，不存在时返回空
     */
    String selectInvitableUserId(@Param("username") String username, @Param("now") String now);

    /**
     * 在邀请确认事务中锁定账号，复核登录票据对应的密码摘要及账号版本。
     * @param username 已认证账号
     * @param now 当前业务时间
     * @return 当前有效认证凭证
     */
    UserCredentialVO lockLoginCredential(@Param("username") String username, @Param("now") String now);

    /**
     * 在已验证旧凭证后原子替换为安全哈希，防止覆盖并发修改的密码。
     * @param userId 用户业务 ID
     * @param previousPassword 已精确验证的历史凭证
     * @param password 新的单向哈希
     * @param now 当前业务时间
     * @return 成功更新的记录数
     */
    int upgradeCredential(@Param("userId") String userId, @Param("previousPassword") String previousPassword,
                          @Param("password") String password, @Param("now") String now);

    /**
     * 已验证当前凭证并阻断旧会话后更新密码与全局授权版本，旧凭证或版本变化时不写入。
     * @param userId 当前认证用户业务ID
     * @param previousPassword 已验证的原始存储凭证
     * @param previousVersion 当前账号授权版本
     * @param password 新的不可逆密码哈希
     * @param now 当前业务时间
     * @return 成功修改的记录数
     */
    int changeCredential(@Param("userId") String userId, @Param("previousPassword") String previousPassword,
                         @Param("previousVersion") long previousVersion, @Param("password") String password,
                         @Param("now") String now);

    /**
     * 本人经已验证联系方式恢复凭证，允许解除密码到期但不恢复冻结、删除或账号有效期。
     * @param userId 目标用户业务ID
     * @param previousPassword 数据库中的原密码凭证
     * @param previousVersion 原账号授权版本
     * @param password 待持久化的新密码哈希
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int recoverCredential(@Param("userId") String userId, @Param("previousPassword") String previousPassword,
                          @Param("previousVersion") long previousVersion, @Param("password") String password,
                          @Param("now") String now);

    /**
     * 在已认证的恢复流程中推进持久账号版本，不修改密码及密码修改时间。
     * @param userId 用户业务ID
     * @param previousPassword 已验证且重新读取的凭证
     * @param previousVersion 当前账号授权版本
     * @param now 当前业务时间
     * @return 成功推进的记录数
     */
    int advanceAuthVersion(@Param("userId") String userId, @Param("previousPassword") String previousPassword,
                           @Param("previousVersion") long previousVersion, @Param("now") String now);

    List<UserVO> selectByQO(UserQO userQO);



    /**
     * 查询安全流程专用账号投影，包含待激活身份，调用方不得直接输出。
     * @param username 待解析或登记的用户账号
     * @return 内部账号安全投影，不得直接输出
     */
    AccountSecurityVO selectSecurityAccount(@Param("username") String username);

    /**
     * 锁定账号，防止验证码兑换与密码、联系方式修改并发。
     * @param userId 目标用户业务ID
     * @return 已锁定的账号安全投影，不存在时为空
     */
    AccountSecurityVO lockSecurityAccount(@Param("userId") String userId);

    /**
     * 已验证联系方式仅通过独立HMAC索引解析真实账号。
     * @param type 已验证的联系方式类型
     * @param hash 联系方式的独立HMAC索引
     * @return 已验证联系方式匹配的真实账号编码，无匹配时为空
     */
    String resolveLoginCode(@Param("type") String type, @Param("hash") String hash);

    /**
     * 在邀请事务内登记待激活账号，不设置可用密码。
     * @param id 目标记录的稳定标识
     * @param username 待解析或登记的用户账号
     * @param email 待登记的邮箱密文
     * @param actor 已核验的操作者及上下文
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int insertInvitedAccount(@Param("id") String id, @Param("username") String username,
                             @Param("email") String email, @Param("actor") String actor,
                             @Param("now") String now);

    /**
     * 本人验证邮箱后激活账号；旧版本、非待激活或删除账号不恢复。
     * @param userId 目标用户业务ID
     * @param version 用于并发检测的预期版本
     * @param password 待持久化的新密码哈希
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int activateInvitedAccount(@Param("userId") String userId, @Param("version") long version,
                               @Param("password") String password, @Param("now") String now);

    /**
     * 本人验证新联系方式后维护密文、验证标记、登录索引与版本。
     * @param userId 目标用户业务ID
     * @param version 用于并发检测的预期版本
     * @param type 已验证的联系方式类型
     * @param cipher 经校验的联系方式密文
     * @param hash 联系方式的独立HMAC索引
     * @param enabled 是否允许该已验证联系方式用于登录
     * @param now 当前业务时间
     * @return 实际受影响的记录行数
     */
    int changeVerifiedContact(@Param("userId") String userId, @Param("version") long version,
                              @Param("type") String type, @Param("cipher") String cipher,
                              @Param("hash") String hash, @Param("enabled") boolean enabled,
                              @Param("now") String now);

    int updateProfileBasic(@Param("userId") String userId, @Param("userName") String userName,
                           @Param("mobilePhone") String mobilePhone, @Param("email") String email,
                           @Param("modifyTime") String modifyTime, @Param("modifierId") String modifierId);
}
