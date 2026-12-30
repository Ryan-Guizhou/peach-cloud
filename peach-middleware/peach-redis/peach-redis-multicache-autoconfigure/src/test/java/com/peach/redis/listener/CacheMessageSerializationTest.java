package com.peach.redis.listener;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 缓存消息SerializationTest。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */

class CacheMessageSerializationTest {

    @Test
    void shouldPreserveKeyDigestAfterRoundTrip() {
        CacheMessage original = new CacheMessage("a".repeat(64), "b".repeat(64));
        assertThat(CacheMessageCodec.deserialize(CacheMessageCodec.serialize(original))).isEqualTo(original);
    }

    @Test
    void jsonPubSubMustNotExposeBusinessKey() {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> new CacheMessage("a".repeat(64), "private:user@example.invalid"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
