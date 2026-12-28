package com.peach.redission.common;

import org.aspectj.lang.JoinPoint;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Abstracy锁Info处理器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/22 10:18
 */
public abstract class AbstractLockInfoHandle implements LockInfoHandle{

    /**
     * 区分分布式锁的键前缀。
     */
    private static final String LOCK_PREFIX_NAME = "LOCK_DISTRIBUTE_ID";

    @Override
    public String getLockName(JoinPoint joinPoint, String name, String[] keys) {
        return getLockPrefixName() + ":" + name + ":" +getRealKey(joinPoint, keys);
    }

    @Override
    public String getAssemblyLockName(String name, String[] keys) {
        List<String> keyList = Arrays.stream(keys).toList();
        return LOCK_PREFIX_NAME + ":" + name + ":" + String.join("-", keyList);
    }

    /**
     * 解析业务锁的实际键名。
     *
     * @param joinPoint 调用连接点
     * @param keys 目标键集合
     * @return 完整锁键
     */
    private String getRealKey(JoinPoint joinPoint,String[] keys){
        List<String> keyList = new ArrayList<>();
        for (String key : keys) {
            String content = getContent(joinPoint.getArgs(), key);
            keyList.add(content);
        }
        return Optional.ofNullable(keyList)
                .map(list -> list.stream().collect(Collectors.joining("-")))
                .orElseThrow(() -> new RuntimeException("key is null"));
    }

    /**
     * 提取参与构造锁键的参数内容。
     *
     * @param objects 待检查对象
     * @param content 业务内容
     * @return 键参数内容
     */
    private String getContent(Object[] objects,String content){
        SpelParse spelParse = SpelParse.create();
        for (int i = 0; i < objects.length; i++) {
            spelParse.setVariable("p" + i, objects[i]);
        }
        return spelParse.parseExpression(content);
    }

    /**
     * 取得构造互斥键时的业务前缀。
     *
     * @return 锁键前缀
     */
    public abstract String getLockPrefixName();
}
