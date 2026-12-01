package com.peach.auth.dao;

import com.peach.auth.vo.UserVO;
import com.peach.auth.vo.UserCredentialVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.UserDO;
import com.peach.auth.qo.UserQO;
import com.peach.satoken.context.UserContext;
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
     * 查询当前租户、机构下有效的成员账号，不使用账号的默认租户作为授权依据。
     * @param query 用户筛选条件
     * @param actor 当前可信身份
     * @param operation 服务端注册操作
     * @param resourceCode 服务端固定 API 资源编码
     * @return 当前作用域可见的成员安全投影
     */
    List<UserVO> selectScopedByQO(@Param("query") UserQO query, @Param("actor") UserContext actor,
                                  @Param("operation") String operation, @Param("resourceCode") String resourceCode);

    int updateProfileBasic(@Param("userId") String userId, @Param("userName") String userName,
                           @Param("mobilePhone") String mobilePhone, @Param("email") String email,
                           @Param("modifyTime") String modifyTime, @Param("modifierId") String modifierId);
}
