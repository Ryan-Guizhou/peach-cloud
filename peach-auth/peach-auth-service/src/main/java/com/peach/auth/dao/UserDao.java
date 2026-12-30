package com.peach.auth.dao;

import com.peach.auth.vo.UserVO;
import com.peach.common.PeachDao;
import com.peach.common.annoation.MybatisDao;
import com.peach.auth.entity.UserDO;
import com.peach.auth.qo.UserQO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户数据访问。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 15:52
 */
@MybatisDao
public interface UserDao extends PeachDao<UserDO, UserVO> {

    /**
     * 仅在登录标识唯一匹配时取得锁定计数使用的用户 ID。
     *
     * @param username 登录标识
     * @return 唯一用户 ID，未匹配或有歧义时为空
     */
    String selectLoginUserId(@Param("username") String username);

    /**
     * 用账号和凭证匹配登录用户。
     *
     * @param username 登录账号
     * @param password 登录凭证
     * @return 匹配的用户，未命中时为空
     */
    UserVO login(@Param("username") String username, @Param("password") String password);

    /**
     * 查询符合管理端筛选条件的用户。
     *
     * @param userQO 用户筛选条件
     * @return 用户列表
     */
    List<UserVO> selectByQO(UserQO userQO);

    /**
     * 更新用户可编辑的基本资料。
     *
     * @param userId 用户标识
     * @param userName 用户名称
     * @param mobilePhone 手机号码
     * @param email 邮件地址
     * @param modifyTime 修改时间
     * @param modifierId 修改人标识
     * @return 更新的用户数
     */
    int updateProfileBasic(@Param("userId") String userId, @Param("userName") String userName,

                           @Param("mobilePhone") String mobilePhone, @Param("email") String email,
                           @Param("modifyTime") String modifyTime, @Param("modifierId") String modifierId);

    /** 仅当当前凭证和有效机构关系同时匹配时更新本人密码。 */
    int changeOwnPassword(@Param("userId") String userId, @Param("orgId") String orgId,
                          @Param("currentPassword") String currentPassword, @Param("newPassword") String newPassword);
}
