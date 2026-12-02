package com.peach.auth.service;

import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.dto.ChangePasswordDTO;
import com.peach.auth.dto.SwitchContextDTO;
import com.peach.auth.dto.UserDTO;
import com.peach.common.response.Response;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.dto.SelectContextDTO;
import com.peach.auth.qo.UserQO;
import com.peach.auth.vo.UserVO;
import com.peach.auth.vo.LoginInitVO;

/**
 * 定义用户基础维护、认证与上下文切换契约；未开放的自助注册不得声明写入成功。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/1/9 16:44
 */
public interface IUserService {

    /**
     * 分页查询用户列表。
     *
     * @param userQO 查询条件
     * @return 分页结果
     */
    PageInfo<UserVO> pageList(UserQO userQO);

    /**
     * 用户登录。
     *
     * @param loginDTO 登录参数
     * @return 登录结果
     */
    Response login(LoginDTO loginDTO);

    /**
     * 原子消费认证票据并重新验证所选租户机构，成功后才签发业务令牌。
     * @param input 票据及待选择的租户机构
     * @return 登录信息或明确失败
     */
    Response selectContext(SelectContextDTO input);

    /**
     * 切换当前租户机构上下文。
     *
     * @param switchContextDTO 上下文参数
     * @return 切换后的登录信息
     */
    Response switchContext(SwitchContextDTO switchContextDTO);

    /**
     * 返回当前已验证身份和目前可切换的空间，不重建令牌或追加权限。
     * @return 当前可信身份和可切换空间的响应
     */
    Response context();

    /**
     * 只返回当前令牌已签发的导航、按钮和API快照；最新许可需要重新认证。
     * @return 当前令牌已签发的权限快照响应
     */
    Response permissions();

    /**
     * 修改当前认证用户密码，校验原密码及验证码，在新密码提交前阻断旧会话。
     * @param input 当前密码、新密码及必要验证信息
     * @return 修改成功或安全失败响应
     */
    Response changePassword(ChangePasswordDTO input);

    /**
     * 获取登录前所需的系统信息和密码加密公钥。
     *
     * @return 登录初始化信息
     */
    LoginInitVO initLogin();

    /**
     * 保留自助注册入口；能力未开放时返回失败，不创建用户。
     *
     * @param registerDTO 注册参数
     * @return 注册结果
     */
    Response register(RegisterDTO registerDTO);

    /**
     * 根据用户ID查询用户。
     *
     * @param id 用户ID
     * @return 用户信息
     */
    UserVO selectUserById(String id);

    /**
     * 新增用户。
     *
     * @param userDTO 新增参数
     */
    void add(UserDTO userDTO);

    /**
     * 根据用户ID删除用户。
     *
     * @param id 用户ID
     */
    void delById(String id);

    /**
     * 更新用户。
     *
     * @param userDTO 更新参数
     */
    void update(UserDTO userDTO);

}
