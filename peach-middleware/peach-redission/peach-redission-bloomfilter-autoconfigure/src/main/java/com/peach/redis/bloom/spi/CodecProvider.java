package com.peach.redis.bloom.spi;

import org.redisson.client.codec.Codec;
import org.redisson.codec.JsonJacksonCodec;

/**
 * Codec提供者。
 * 默认提供单例的 Jackson JSON 与字符串编解码器实现。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
public interface CodecProvider {
    /**
     * 创建供 Redis 客户端使用的编解码器。
     *
     * @return 客户端编解码器
     */
    Codec codec();

    /**
     * 取得编解码提供者的注册名称。
     *
     * @return 提供者注册名
     */
    String getName();

    /**
     * 使用默认 Jackson 实现处理 Redis 数据。
     *
     * @return 默认编码实现
     */
    static CodecProvider defaultJacksonCodec() {
        return DefaultJacksonCodecProvider.INSTANCE;
    }

    /**
     * 默认JacksonCodec提供者。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2026/3/20 16:58
     */

    final class DefaultJacksonCodecProvider implements CodecProvider {

        /**
         * 复用的默认 Jackson 编码器提供者。
         */
        private static final DefaultJacksonCodecProvider INSTANCE = new DefaultJacksonCodecProvider();
        private final Codec singleton = new JsonJacksonCodec();

        private DefaultJacksonCodecProvider() {
        }

        @Override
        public Codec codec() {
            return singleton;
        }

        @Override
        public String getName() {
            return "json-jackson";
        }
    }
}
