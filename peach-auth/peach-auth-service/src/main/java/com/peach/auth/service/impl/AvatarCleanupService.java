package com.peach.auth.service.impl;

import com.peach.auth.dao.AvatarCleanupTaskDao;
import com.peach.auth.dao.UserAvatarHistoryDao;
import com.peach.auth.vo.AvatarCleanupTaskVO;
import com.peach.common.exception.BusinessException;
import com.peach.common.unique.UniqueIdFacade;
import com.peach.common.util.DateUtil;
import com.peach.common.util.ThrowUtil;
import com.peach.fileservice.openfeign.FileFeignClient;
import com.peach.redission.distrbutedlock.support.DistributedLockTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Indexed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 跨服务头像清理持久补偿，账号锁覆盖引用复核及外部删除。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:00
 */
@Slf4j
@Indexed
@Service
@RequiredArgsConstructor
public class AvatarCleanupService {
    private final AvatarCleanupTaskDao tasks;
    private final UserAvatarHistoryDao history;
    private final FileFeignClient files;
    private final DistributedLockTemplate locks;

    /** 新上传返回文件ID后立刻独立提交候选，即使关联历史事务回滚仍可可靠清理。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void register(String userId, String fileId) {
        tasks.register(UniqueIdFacade.generateUuid(), userId, fileId, DateUtil.nowTime(), after(600));
    }

    /** 有界读取持久任务，不扫描Redis。 */
    public List<AvatarCleanupTaskVO> candidates() {
        return tasks.candidates(DateUtil.nowTime());
    }

    /** 文件服务已落库但调用方未收到响应时，补登持久候选；执行阶段仍在账号锁内复核。 */
    public void recoverOrphans() {
        String cutoff = LocalDateTime.now().minusHours(24).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        for (var candidate : tasks.orphanFiles(cutoff)) {
            tasks.register(UniqueIdFacade.generateUuid(), candidate.getUserId(), candidate.getFileId(),
                    DateUtil.nowTime(), after(600));
        }
    }

    /** 重复或过期任务按版本认领；活跃引用存在时取消该清理候选。 */
    public void execute(AvatarCleanupTaskVO task) {
        if (tasks.claim(task, DateUtil.nowTime(), after(300)) != 1) {
            return;
        }
        try {
            locks.call("USER_PROFILE", task.getUserId(), () -> {
                if (history.countFileReferences(task.getUserId(), task.getFileId()) > 0) {
                    tasks.finish(task, "CANCELLED", DateUtil.nowTime(), after(600));
                    return null;
                }
                var response = files.cleanupIdentityAvatar(task.getFileId(), task.getUserId(),
                        "identity.avatar.cleanup", task.getUserId());
                ThrowUtil.throwIf(response == null || !response.isSuccess(),
                        () -> new BusinessException("Avatar cleanup was not confirmed"));
                tasks.finish(task, "SUCCESS", DateUtil.nowTime(), after(600));
                return null;
            });
        } catch (RuntimeException exception) {
            tasks.finish(task, "PENDING", DateUtil.nowTime(), after(Math.min(3600,
                    30 * (1 << Math.min(7, task.getAttempts())))));
            log.warn("Avatar cleanup awaits retry, taskId={}, errorType={}", task.getId(), exception.getClass().getSimpleName());
        }
    }

    private String after(int seconds) {
        return LocalDateTime.now().plusSeconds(seconds).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
