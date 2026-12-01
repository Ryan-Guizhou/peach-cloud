package com.peach.auth.service.impl;

import com.peach.satoken.context.SecurityContextHolder;
import jakarta.annotation.Nullable;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Indexed;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.auth.service.support.UserSensitiveFieldSupport;
import com.peach.auth.dao.UserAvatarHistoryDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.dto.UserProfileUpdateDTO;
import com.peach.auth.entity.UserAvatarHistoryDO;
import com.peach.auth.qo.UserQO;
import com.peach.auth.service.IUserProfileService;
import com.peach.auth.vo.AvatarHistoryVO;
import com.peach.auth.vo.UserProfileVO;
import com.peach.auth.vo.UserVO;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.response.Response;
import com.peach.common.util.DateUtil;
import com.peach.common.util.StringUtil;
import com.peach.fileservice.openfeign.FileFeignClient;
import com.peach.fileservice.vo.FileDownloadUrlVO;
import com.peach.fileservice.vo.FileUploadVO;
import com.peach.satoken.constant.SatokenConstant;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 用户资料服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements IUserProfileService {

    /**
     * 头像文件允许的最大字节数，5MB。
     */
    private static final long MAX_AVATAR_SIZE = 5L * 1024L * 1024L;
    /**
     * 保留的历史头像数量。
     */
    private static final int MAX_AVATAR_HISTORY = 10;
    /**
     * 头像文件的业务类型。
     */
    private static final String AVATAR_BIZ_TYPE = "USER_AVATAR";
    /**
     * 头像文件的业务标签。
     */
    private static final String AVATAR_BIZ_TAG = "PROFILE_AVATAR";

    /**
     * 更新用户资料时使用的分布式锁名。
     */
    private static final String USER_PROFILE_LOCK = "USER_PROFILE";

    private final UserDao userDao;

    private final UserAvatarHistoryDao userAvatarHistoryDao;

    private final FileFeignClient fileFeignClient;

    private final ObjectMapper objectMapper;

    private final StringRedisTemplate stringRedisTemplate;

    private final DistributedLockTemplate distributedLockTemplate;

    @Override
    public UserProfileVO getCurrentProfile() {
        String userId = SecurityContextHolder.currentUserId();
        UserQO query = new UserQO();
        query.setUserId(userId);
        List<UserVO> users = userDao.selectByQO(query);
        if (CollectionUtils.isEmpty(users)) {
            throw new IllegalStateException("This user is not exist");
        }
        UserVO user = users.get(0);
        UserSensitiveFieldSupport.decryptUserFields(user);
        List<AvatarHistoryVO> history = loadAvatarHistory(userId);

        UserProfileVO profile = new UserProfileVO();
        profile.setUserId(user.getUserId());
        profile.setUserCode(user.getUserCode());
        profile.setUserName(user.getUserName());
        profile.setMobilePhone(user.getMobilePhone());
        profile.setEmail(user.getEmail());
        profile.setStatus(user.getStatus());
        profile.setLastestLogin(user.getLastestLogin());
        profile.setDefaultOrgId(user.getDefaultOrgId());
        profile.setAvatarHistory(history);
        profile.setCurrentAvatar(findCurrent(history));
        return profile;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserProfileVO updateCurrentProfile(UserProfileUpdateDTO updateDTO) {
        String userId = SecurityContextHolder.currentUserId();
        return distributedLockTemplate.call(USER_PROFILE_LOCK, userId, () -> {
            String userName = normalizeRequired(updateDTO.getUserName(), "User name must not be blank");
            String mobilePhone = SensitiveFieldCipher.encrypt(normalizeOptional(updateDTO.getMobilePhone()));
            String email = SensitiveFieldCipher.encrypt(normalizeOptional(updateDTO.getEmail()));
            int affected = userDao.updateProfileBasic(userId, userName, mobilePhone, email, DateUtil.nowTime(), userId);
            if (affected != 1) {
                throw new IllegalStateException("Profile update failed");
            }
            putProfileCacheField(userId, SatokenConstant.USER_PROFILE_FIELD_USER_NAME, Objects.requireNonNull(userName));
            return getCurrentProfile();
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AvatarHistoryVO uploadAvatar(MultipartFile file) {
        validateAvatar(file);
        String userId = SecurityContextHolder.currentUserId();
        FileUploadVO uploaded = requireData(fileFeignClient.upload(file, AVATAR_BIZ_TYPE, userId,
                AVATAR_BIZ_TAG, file.getOriginalFilename(), file.getContentType(), "用户头像", null),
                FileUploadVO.class, "Avatar upload failed");
        if (StringUtil.isBlank(uploaded.getFileId())) {
            throw new IllegalStateException("Avatar upload result is missing a file id");
        }

        try {
            return distributedLockTemplate.call(USER_PROFILE_LOCK, userId, () -> {
                List<AvatarHistoryVO> existing = userAvatarHistoryDao.selectActiveByUserId(userId);
                String now = DateUtil.nowTime();
                for (int index = 0; index < existing.size(); index++) {
                    AvatarHistoryVO item = existing.get(index);
                    userAvatarHistoryDao.updateOrder(item.getAvatarHistoryId(), userId, index + 2, 0, now, userId);
                }

                UserAvatarHistoryDO historyDO = new UserAvatarHistoryDO();
                historyDO.setAvatarHistoryId(UniqueIdFacade.nextId());
                historyDO.setUserId(userId);
                historyDO.setFileId(uploaded.getFileId());
                historyDO.setSortNo(1);
                historyDO.setIsCurrent(1);
                historyDO.setIsDelete(0);
                historyDO.fillCreateTime(userId);
                userAvatarHistoryDao.insert(historyDO);

                if (existing.size() >= MAX_AVATAR_HISTORY) {
                    List<AvatarHistoryVO> overflow = existing.subList(MAX_AVATAR_HISTORY - 1, existing.size());
                    markOverflowDeleted(userId, overflow, now);
                }
                return requireCurrent(loadAvatarHistory(userId));
            });
        } catch (RuntimeException exception) {
            safeDeleteFile(uploaded.getFileId());
            throw exception;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AvatarHistoryVO selectAvatar(String avatarHistoryId) {
        if (StringUtil.isBlank(avatarHistoryId)) {
            throw new IllegalArgumentException("Avatar history id must not be blank");
        }
        String userId = SecurityContextHolder.currentUserId();
        return distributedLockTemplate.call(USER_PROFILE_LOCK, userId, () -> {
            List<AvatarHistoryVO> history = userAvatarHistoryDao.selectActiveByUserId(userId);
            AvatarHistoryVO selected = null;
            for (AvatarHistoryVO item : history) {
                if (avatarHistoryId.equals(item.getAvatarHistoryId())) {
                    selected = item;
                    break;
                }
            }
            if (selected == null) {
                throw new IllegalArgumentException("Avatar history does not exist or does not belong to the current user");
            }

            List<AvatarHistoryVO> reordered = new ArrayList<>();
            reordered.add(selected);
            for (AvatarHistoryVO item : history) {
                if (!avatarHistoryId.equals(item.getAvatarHistoryId())) {
                    reordered.add(item);
                }
            }
            String now = DateUtil.nowTime();
            for (int index = 0; index < reordered.size(); index++) {
                AvatarHistoryVO item = reordered.get(index);
                userAvatarHistoryDao.updateOrder(item.getAvatarHistoryId(), userId, index + 1,
                        index == 0 ? 1 : 0, now, userId);
            }
            return requireCurrent(loadAvatarHistory(userId));
        });
    }

    private void validateAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose an avatar image");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new IllegalArgumentException("Avatar file must not exceed 5MB");
        }
        String contentType = file.getContentType();
        boolean jpeg = "image/jpeg".equalsIgnoreCase(contentType);
        boolean png = "image/png".equalsIgnoreCase(contentType);
        if (!jpeg && !png) {
            throw new IllegalArgumentException("Avatar must be a JPG or PNG file");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = new byte[8];
            int length = input.read(header);
            boolean jpegHeader = length >= 3 && (header[0] & 0xff) == 0xff
                    && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff;
            boolean pngHeader = length == 8 && (header[0] & 0xff) == 0x89
                    && header[1] == 0x50 && header[2] == 0x4e && header[3] == 0x47
                    && header[4] == 0x0d && header[5] == 0x0a && header[6] == 0x1a && header[7] == 0x0a;
            if ((jpeg && !jpegHeader) || (png && !pngHeader)) {
                throw new IllegalArgumentException("Avatar content does not match the image format");
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("Cannot read the avatar file", exception);
        }
    }

    private List<AvatarHistoryVO> loadAvatarHistory(String userId) {
        List<AvatarHistoryVO> history = userAvatarHistoryDao.selectActiveByUserId(userId);
        if (CollectionUtils.isEmpty(history)) {
            return List.of();
        }
        for (AvatarHistoryVO item : history) {
            item.setAvatarUrl(resolveAvatarUrl(item.getFileId()));
        }
        return history;
    }

    private String resolveAvatarUrl(String fileId) {
        try {
            FileDownloadUrlVO result = requireData(fileFeignClient.getUrl(fileId),
                    FileDownloadUrlVO.class, "Failed to get the avatar address");
            return result.getUrl();
        } catch (RuntimeException exception) {
            log.warn("Failed to resolve temporary avatar URL, fileId={}", fileId);
            return null;
        }
    }

    private void markOverflowDeleted(String userId, List<AvatarHistoryVO> overflow, String now) {
        List<String> historyIds = new ArrayList<>();
        for (AvatarHistoryVO item : overflow) {
            historyIds.add(item.getAvatarHistoryId());
        }
        userAvatarHistoryDao.markDeleted(historyIds, userId, now, userId);
        for (AvatarHistoryVO item : overflow) {
            safeDeleteFile(item.getFileId());
        }
    }

    private void safeDeleteFile(String fileId) {
        try {
            Response response = fileFeignClient.delete(fileId);
            if (response == null || !response.isSuccess()) {
                log.warn("Avatar file cleanup was not successful, fileId={}", fileId);
            }
        } catch (RuntimeException exception) {
            log.warn("Avatar file cleanup failed, fileId={}", fileId);
        }
    }

    private String normalizeRequired(String value, String message) {
        String normalized = normalizeOptional(value);
        if (StringUtil.isBlank(normalized)) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }

    private String normalizeOptional(String value) {
        return StringUtil.trim(value);
    }

    private AvatarHistoryVO findCurrent(List<AvatarHistoryVO> history) {
        for (AvatarHistoryVO item : history) {
            if (Integer.valueOf(1).equals(item.getIsCurrent())) {
                return item;
            }
        }
        return null;
    }

    private AvatarHistoryVO requireCurrent(List<AvatarHistoryVO> history) {
        AvatarHistoryVO current = findCurrent(history);
        if (current == null) {
            throw new IllegalStateException("Current avatar status update failed");
        }
        return current;
    }

    private <T> T requireData(Response response, Class<T> type, String message) {
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new IllegalStateException(message);
        }
        return objectMapper.convertValue(response.getData(), type);
    }

    private void putProfileCacheField(String userId, String field, @Nullable String value) {
        if (value != null) {
            stringRedisTemplate.opsForHash().put(SatokenConstant.USER_PROFILE_CACHE_PREFIX + userId, field, value);
        }
    }
}
