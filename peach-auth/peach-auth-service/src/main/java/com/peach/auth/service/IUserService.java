package com.peach.auth.service;

import com.peach.auth.dto.ChangePasswordDTO;
import com.github.pagehelper.PageInfo;
import com.peach.auth.dto.RegisterDTO;
import com.peach.auth.dto.SwitchContextDTO;
import com.peach.auth.dto.UserDTO;
import com.peach.auth.group.LoginGroup;
import com.peach.common.PeachGroup;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.response.Response;
import com.peach.auth.dto.LoginDTO;
import com.peach.auth.qo.UserQO;
import com.peach.auth.vo.UserVO;
import com.peach.auth.vo.LoginInitVO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.ConvertGroup;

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
    PageInfo<UserVO> pageList(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid UserQO userQO);

    /**
     * 用户登录。
     *
     * @param loginDTO 登录参数
     * @return 登录结果
     */
    Response login(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = LoginGroup.Login.class) LoginDTO loginDTO);

    /**
     * 切换当前机构上下文。
     *
     * @param switchContextDTO 上下文参数
     * @return 切换后的登录信息
     */
    Response switchContext(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid SwitchContextDTO switchContextDTO);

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
    Response register(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = LoginGroup.Register.class) RegisterDTO registerDTO);

    /**
     * 根据用户ID查询用户。
     *
     * @param id 用户ID
     * @return 用户信息
     */
    UserVO selectUserById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 新增用户。
     *
     * @param userDTO 新增参数
     */
    void add(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.InsertGroup.class) UserDTO userDTO);

    /**
     * 根据用户ID删除用户。
     *
     * @param id 用户ID
     */
    void delById(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String id);

    /**
     * 更新用户。
     *
     * @param userDTO 更新参数
     */
    void update(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid
            @ConvertGroup(to = PeachGroup.UpdateGroup.class) UserDTO userDTO);


    /** 校验当前密码并在更新提交后注销该账号全部会话。 */
    Response changePassword(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid ChangePasswordDTO request);
}
