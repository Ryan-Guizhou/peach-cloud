package com.peach.observability.core;

import java.util.UUID;

/**
 * Uuid请求Id生成器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public final class UuidRequestIdGenerator implements RequestIdGenerator {

    @Override
    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
