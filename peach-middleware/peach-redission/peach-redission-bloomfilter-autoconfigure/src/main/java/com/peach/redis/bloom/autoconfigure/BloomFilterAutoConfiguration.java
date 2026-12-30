package com.peach.redis.bloom.autoconfigure;


import com.peach.redis.bloom.constant.SpiConstant;
import com.peach.redis.bloom.core.BloomFilterManager;
import org.springframework.core.env.Environment;
import com.peach.redis.bloom.spi.BloomScalePolicy;
import com.peach.redis.bloom.spi.CodecProvider;
import com.peach.redis.bloom.spi.KeyNamingStrategy;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Primary;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/**
 * 布隆过滤器的自动装配，提供默认的 {@link com.peach.redis.bloom.core.BloomFilterManager} 实现。
 * 支持通过 SPI 覆盖命名策略、编解码器与扩容策略；
 * 同时允许用户自定义 Bean 覆盖（使用 @ConditionalOnMissingBean）。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Slf4j
@AutoConfiguration
@AutoConfigureAfter(name = "com.peach.redisson.autoconfigure.PeachRedissonAutoConfiguration")
@EnableConfigurationProperties(BloomFilterProperties.class)
@ConditionalOnProperty(prefix = "peach.redis.bloom", name = "enabled", matchIfMissing = true)
public class BloomFilterAutoConfiguration {


    /**
     * 装配分段布隆过滤器服务。
     *
     * @param redissonClient Redisson客户端
     * @param properties 组件配置
     * @return 分段过滤器服务
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(BloomFilterManager.class)
    public BloomFilterManager bloomFilterManager(RedissonClient redissonClient,
                                                 BloomFilterProperties properties, Environment environment) {

        log.info("Starting BloomFilterManager auto-configuration");

        // 使用增强的SPI加载方法
        CodecProvider codecProvider = loadSpiImplementation(CodecProvider.class,
                CodecProvider.defaultJacksonCodec(), SpiConstant.CODEC_SPI_NAME);

        KeyNamingStrategy keyNaming = loadSpiImplementation(KeyNamingStrategy.class,
                KeyNamingStrategy.defaultStrategy(), SpiConstant.KEY_NAMING_SPI_NAME);

        BloomScalePolicy scalePolicy = loadSpiImplementation(BloomScalePolicy.class,
                BloomScalePolicy.defaultPolicy(), SpiConstant.SCALE_POLICY_SPI_NAME);

        // 汇总报告
        log.info("BloomFilterManager Configuration Summary:");
        log.info("Codec Provider: {}", getImplementationName(codecProvider));
        log.info("Key Naming: {}", getImplementationName(keyNaming));
        log.info("Scale Policy: {}", getImplementationName(scalePolicy));

        return new BloomFilterManager(redissonClient, properties,
                codecProvider, keyNaming, scalePolicy, environment.getProperty("spring.application.name", "local"));
    }


    /**
     * 获取实现名称的统一方法
     */
    private <T> String getImplementationName(T implementation) {
        String className = implementation.getClass().getSimpleName();

        if (implementation instanceof CodecProvider codecProvider) {
            return String.format("%s(%s)", className, codecProvider.getName());
        } else if (implementation instanceof KeyNamingStrategy keyNamingStrategy) {
            return String.format("%s(%s)", className, keyNamingStrategy.getName());
        } else if (implementation instanceof BloomScalePolicy bloomScalePolicy) {
            return String.format("%s(%s)", className, bloomScalePolicy.getName());
        }

        return className;
    }

    /**
     * 完整的SPI加载方法，包含详细日志
     */
    private <T> T loadSpiImplementation(Class<T> spiClass, T defaultImpl, String spiName) {
        int implementationCount = 0;

        try {
            ServiceLoader<T> loader = ServiceLoader.load(spiClass);
            List<T> implementations = new ArrayList<>();
            List<String> implementationNames = new ArrayList<>();

            // 遍历所有实现
            for (T implementation : loader) {
                implementations.add(implementation);
                String implName = getImplementationName(implementation);
                implementationNames.add(implName);
                implementationCount++;

                log.info("Discovered implementation: {}", implName);
            }


            if (implementations.isEmpty()) {
                log.warn("SPI LOAD RESULT: No custom implementation found for {}", spiName);
                return defaultImpl;
            } else {
                T selected = implementations.get(0);
                log.info("SPI LOAD RESULT: Successfully loaded {} implementation(s)", implementationCount);
                if (implementationCount > 1) {
                    log.info("All available implementations: {}", implementationNames);
                }
                return selected;
            }

        } catch (Exception e) {
            log.error("Cannot load SPI implementation for {}, errorType={}", spiName, e.getClass().getSimpleName());
            log.warn("Falling back to default implementation due to error");
            return defaultImpl;
        }
    }
}
