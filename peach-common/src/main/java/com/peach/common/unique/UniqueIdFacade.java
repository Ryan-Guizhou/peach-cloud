package com.peach.common.unique;

/**
 * 全局统一 ID 生成工具类（门面），支持基于 SPI 扩展的多种 ID 生成算法。开箱即用支持以下算法：
 * UniqueGeneratorConst#UUID：32 位无短横线
 * UUID（默认兼顾存量兼容，格式如：c0a80164e8b84d9f95712e411234abcd）
 * 。UniqueGeneratorConst#NANOID：21 位紧凑 URL 安全
 * ID（格式如：V1StGXR8_Z5jdHi6B-myT）。UniqueGeneratorConst#SNOWFLAKE：64 位有序递增雪花
 * ID（格式如：1834273829103829102，支持转 long）。启动参数与环境变量配置： 默认算法切换：系统属性
 * -Dpeach.common.id.type=nanoid 或环境变量 PEACH_COMMON_ID_TYPE=nanoid。雪花算法机器
 * ID：系统属性 -Dpeach.common.id.snowflake.worker-id=2 或环境变量
 * PEACH_COMMON_ID_SNOWFLAKE_WORKER_ID。雪花算法数据中心 ID：系统属性
 * -Dpeach.common.id.snowflake.datacenter-id=1 或环境变量
 * PEACH_COMMON_ID_SNOWFLAKE_DATACENTER_ID。多级兜底策略：未显式配置时，默认算法自动回退至
 * uuid；雪花算法自动根据本机 IP 与 MAC 特征哈希推导，完全零配置即可安全运行。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2024/10/10 15:22
 */
public final class UniqueIdFacade {


    private UniqueIdFacade() {
        throw new IllegalStateException("Utility class");
    }

    public static String nextId() {
        return UniqueGeneratorRegistry.getDefaultGenerator().nextId();
    }

    public static String nextId(String type) {
        return UniqueGeneratorRegistry.getGenerator(type).nextId();
    }

    public static long nextLongId() {
        return UniqueGeneratorRegistry.getGenerator(UniqueGeneratorConst.SNOWFLAKE).nextLongId();
    }

    public static String generateUuid() {
        return nextId(UniqueGeneratorConst.UUID);
    }

    public static String generateNanoId() {
        return nextId(UniqueGeneratorConst.NANOID);
    }

    public static String generateSnowflakeId() {
        return nextId(UniqueGeneratorConst.SNOWFLAKE);
    }

    public static UniqueGenerator getGenerator(String type) {
        return UniqueGeneratorRegistry.getGenerator(type);
    }

}
