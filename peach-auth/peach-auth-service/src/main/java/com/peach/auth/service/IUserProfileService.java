package com.peach.auth.service;

import com.peach.auth.vo.AvatarHistoryVO;
import com.peach.auth.dto.UserProfileUpdateDTO;
import com.peach.auth.vo.UserProfileVO;
import com.peach.common.constant.ValidationMessageKey;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 当前用户个人资料的读写契约，敏感字段按输出边界脱敏。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */

public interface IUserProfileService {

    /**
     * 读取当前登录用户的个人资料。
     *
     * @return 当前用户资料
     */
    UserProfileVO getCurrentProfile();

    /**
     * 保存当前用户提交的资料变更。
     *
     * @param updateDTO 资料变更请求
     * @return 更新后的个人资料
     */
    UserProfileVO updateCurrentProfile(
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) @Valid UserProfileUpdateDTO updateDTO);

    /**
     * 上传并登记当前用户的头像。
     *
     * @param file 源文件
     * @return 新头像记录
     */
    AvatarHistoryVO uploadAvatar(@NotNull(message = ValidationMessageKey.FIELD_REQUIRED) MultipartFile file);

    /**
     * 从当前用户的历史头像中切换展示图片。
     *
     * @param avatarHistoryId 头像历史标识
     * @return 选定的历史头像
     */
    AvatarHistoryVO selectAvatar(@NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String avatarHistoryId);
}
