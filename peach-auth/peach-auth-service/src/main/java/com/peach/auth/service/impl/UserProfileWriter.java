package com.peach.auth.service.impl;

import com.peach.auth.common.SensitiveFieldCipher;
import com.peach.auth.dao.UserAvatarHistoryDao;
import com.peach.auth.dao.UserDao;
import com.peach.auth.entity.UserAvatarHistoryDO;
import com.peach.auth.vo.AvatarHistoryVO;
import com.peach.common.constant.ValidationMessageKey;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 在用户锁内独立进入事务代理，确保正常返回并释放锁之前完成提交。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/26 18:30
 */
@Slf4j
@Service
@Validated
@RequiredArgsConstructor
public class UserProfileWriter {

    /**
     * 单个账号保留的历史头像数量上限。
     */
    private static final int MAX_AVATAR_HISTORY = 10;

    private final UserDao userDao;

    private final UserAvatarHistoryDao userAvatarHistoryDao;

    /**
     * 仅写入允许用户自行修改的资料，联系方式通过明文校验后在写入前加密。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void updateBasic(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED)
            @Size(max = 50, message = ValidationMessageKey.FIELD_LENGTH) String userName,
            @Size(max = 20, message = ValidationMessageKey.FIELD_LENGTH) String mobilePhone,
            @Email(message = ValidationMessageKey.FIELD_PATTERN)
            @Size(max = 100, message = ValidationMessageKey.FIELD_LENGTH) String email) {
        if (userDao.updateProfileBasic(userId, userName, SensitiveFieldCipher.encrypt(mobilePhone),
                SensitiveFieldCipher.encrypt(email), DateUtil.nowTime(), userId) != 1) {
            throw new IllegalStateException("Profile update failed");
        }
    }

    /**
     * 确认提交后清理溢出头像，确认回滚后补偿新文件。提交结果未知时保留文件供核对。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void appendAvatar(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String fileId,
            @NotNull(message = ValidationMessageKey.FIELD_REQUIRED) Consumer<String> cleanup) {
        List<String> expired = new ArrayList<>();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    expired.forEach(cleanup);
                } else if (status == STATUS_ROLLED_BACK) {
                    cleanup.accept(fileId);
                } else {
                    log.error("Avatar commit status unknown, fileId={}", fileId);
                }
            }
        });
        List<AvatarHistoryVO> existing = userAvatarHistoryDao.selectActiveByUserId(userId);
        String now = DateUtil.nowTime();
        List<String> removed = new ArrayList<>();
        for (int index = 0; index < existing.size(); index++) {
            AvatarHistoryVO item = existing.get(index);
            if (index >= MAX_AVATAR_HISTORY - 1) {
                removed.add(item.getAvatarHistoryId());
                expired.add(item.getFileId());
            } else {
                userAvatarHistoryDao.updateOrder(item.getAvatarHistoryId(), userId, index + 2, 0, now, userId);
            }
        }
        if (!removed.isEmpty() && userAvatarHistoryDao.markDeleted(removed, userId, now, userId) != removed.size()) {
            throw new IllegalStateException("Avatar history cleanup failed");
        }
        UserAvatarHistoryDO history = new UserAvatarHistoryDO();
        history.setAvatarHistoryId(UniqueIdFacade.nextId());
        history.setUserId(userId);
        history.setFileId(fileId);
        history.setSortNo(1);
        history.setIsCurrent(1);
        history.setIsDelete(0);
        history.fillCreateTime(userId);
        userAvatarHistoryDao.insert(history);
    }

    /**
     * 从当前用户的有效历史中选择头像并重排顺序。
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void selectAvatar(
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String userId,
            @NotBlank(message = ValidationMessageKey.FIELD_REQUIRED) String avatarHistoryId) {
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
    }
}
