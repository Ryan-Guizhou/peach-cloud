package com.peach.log.core;

import com.google.common.collect.Lists;
import com.peach.log.vo.UserOperLogVO;
import com.peach.common.util.PeachCollectionUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * UserOperLogQueue相关类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/3/15 0:27
 */
@Slf4j
public class UserOperLogQueue {

    /**
     * 操作日志队列的进程内单例。
     */
    private static final UserOperLogQueue INSTANCE = new UserOperLogQueue();

    private final BlockingQueue<UserOperLogVO> operLogQueue = new LinkedBlockingQueue<>();

    private UserOperLogQueue() {} // 私有构造函数

    public static UserOperLogQueue getInstance() {
        return INSTANCE;
    }

    /**
     * 添加数据到队列中
     *
     * @param userOperLog
     */
    public void addOperLogQueue(UserOperLogVO userOperLog) {
        operLogQueue.add(userOperLog);
    }

    /**
     * 一次性弹出所有数据
     *
     * @return
     */
    public List<UserOperLogVO> getAllUserOperLog() {
        List<UserOperLogVO> resultList = Lists.newArrayList();
        if (PeachCollectionUtil.isEmpty(operLogQueue)){
            return resultList;
        }
        operLogQueue.drainTo(resultList);
        return resultList;
    }

    /**
     * 每轮有界取出记录；完整批次入库失败时由消费者保留原批次重试。
     */
    public List<UserOperLogVO> drainBatch(int maximum) {
        List<UserOperLogVO> rows = Lists.newArrayList();
        operLogQueue.drainTo(rows, maximum);
        return rows;
    }
}
