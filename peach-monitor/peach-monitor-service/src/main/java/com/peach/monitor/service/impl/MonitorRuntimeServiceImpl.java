package com.peach.monitor.service.impl;

import com.peach.monitor.entity.monitor.MonitorSnapshotDTO;
import com.peach.monitor.service.IMonitorRuntimeService;
import com.peach.virtualthread.config.BackpressurePolicy;
import com.peach.virtualthread.config.VirtualThreadProperties;
import com.peach.virtualthread.registry.VirtualExecutorRegistry;
import io.micrometer.core.instrument.Metrics;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.OperatingSystemMXBean;
import java.lang.management.RuntimeMXBean;
import java.lang.management.ThreadMXBean;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.sql.DataSource;

/**
 * 监控Runtime服务实现类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/3/20 16:58
 */
@Service
@RequiredArgsConstructor
@Validated
public class MonitorRuntimeServiceImpl implements IMonitorRuntimeService {

    private final Environment environment;
    private final ObjectProvider<DataSource> dataSourceProvider;
    private final ObjectProvider<RedisConnectionFactory> redisConnectionFactory;
    private final ObjectProvider<DiscoveryClient> discovery;
    private final BrokerMetrics brokerMetrics;
    private final ObjectProvider<VirtualExecutorRegistry> executors;
    private final ObjectProvider<VirtualThreadProperties> virtualThreads;

    /** 总览专用执行组，缺失时沿用串行探测。 */
    private static final String GROUP = "monitor";

    /** 三个探测任务共用的等待上限，单位为纳秒。 */
    private static final long OVERVIEW_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(3);

    /**
     * 专用执行组支持快速拒绝时并行探测，其他情况保持串行。
     *
     * @param result 接收数据库状态的总览
     * @param middleware 接收中间件状态的结果集
     */
    private void overview(MonitorSnapshotDTO result, Map<String, Object> middleware) {
        var registry = executors.getIfAvailable();
        var properties = virtualThreads.getIfAvailable();
        var group = properties == null ? null : properties.getGroups().get(GROUP);
        if (registry == null || group == null || group.getBackpressure() != BackpressurePolicy.REJECT
                || !registry.groupNames().contains(GROUP)) {
            result.setDatabaseInfo(database(false));
            middleware.put("redis", redis(false));
            middleware.put("nacos", nacos(false));
            return;
        }
        long deadline = System.nanoTime() + OVERVIEW_TIMEOUT_NANOS;
        var databaseProbe = submit(registry, () -> database(false));
        var redisProbe = submit(registry, () -> redis(false));
        var nacosProbe = submit(registry, () -> nacos(false));
        result.setDatabaseInfo(await(databaseProbe, deadline));
        middleware.put("redis", await(redisProbe, deadline));
        middleware.put("nacos", await(nacosProbe, deadline));
    }

    /**
     * 向监控组提交单个探测，组满时记录拒绝并返回空值。
     *
     * @param registry 受管执行组注册表
     * @param probe 单个组件的探测动作
     * @return 探测句柄，拒绝时为空
     */
    private Future<Map<String, Object>> submit(VirtualExecutorRegistry registry, Callable<Map<String, Object>> probe) {
        try {
            return registry.submit(GROUP, probe);
        } catch (RejectedExecutionException busy) {
            Metrics.counter("peach.monitor.probe", "result", "rejected").increment();
            return null;
        }
    }

    /**
     * 在共享截止时间内读取结果，超时或中断时尝试取消该探测。
     *
     * @param probe 探测句柄，拒绝提交时为空
     * @param deadline 基于单调时钟的纳秒截止时间
     * @return 组件状态，失败时返回部分可用标记
     */
    private Map<String, Object> await(Future<Map<String, Object>> probe, long deadline) {
        if (probe == null) {
            return Map.of("status", "partial");
        }
        try {
            return probe.get(Math.max(0L, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            probe.cancel(true);
        } catch (TimeoutException timeout) {
            probe.cancel(true);
            Metrics.counter("peach.monitor.probe", "result", "timeout").increment();
        } catch (ExecutionException | CancellationException failed) {
            Metrics.counter("peach.monitor.probe", "result", "failed").increment();
        }
        return Map.of("status", "partial");
    }

    @Override
    public MonitorSnapshotDTO snapshot() {
        return snapshot("");
    }

    @Override
    public MonitorSnapshotDTO snapshot(String section) {
        MonitorSnapshotDTO result = new MonitorSnapshotDTO();
        result.setServiceName(environment.getProperty("spring.application.name", "peach-monitor"));
        Map<String, Object> middleware = new LinkedHashMap<>();
        result.setMiddlewareInfo(middleware);
        switch (section) {
            case "server" -> result.setHostInfo(hostDetails());
            case "jvm" -> result.setJvmInfo(buildJvmInfo());
            case "database" -> result.setDatabaseInfo(database(true));
            case "redis" -> middleware.put("redis", redis(true));
            case "rocketmq" -> middleware.put("rocketmq", brokerMetrics.read());
            case "nacos" -> middleware.put("nacos", nacos(true));
            default -> {
                result.setHostInfo(buildHostInfo());
                result.setJvmInfo(buildJvmInfo());
                overview(result, middleware);
            }
        }
        result.setTimestamp(System.currentTimeMillis());
        return result;
    }

    /**
     * 整理主机运行明细。
     *
     * @return 主机指标明细
     */
    private Map<String, Object> hostDetails() {
        Map<String, Object> info = buildHostInfo();
        try {
            HostMetrics.collect(info);
            info.putIfAbsent("status", "up");
        } catch (RuntimeException | LinkageError unavailable) {
            info.put("status", "partial");
        }
        return info;
    }

    /**
     * 构建主机资源概览。
     *
     * @return 主机概况
     */
    private Map<String, Object> buildHostInfo() {
        Map<String, Object> hostInfo = new LinkedHashMap<String, Object>();
        OperatingSystemMXBean operatingSystemMXBean = ManagementFactory.getOperatingSystemMXBean();
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            hostInfo.put("hostName", localHost.getHostName());
            hostInfo.put("hostAddress", localHost.getHostAddress());
        } catch (Exception e) {
            hostInfo.put("hostName", "unknown");
            hostInfo.put("hostAddress", "unknown");
            hostInfo.put("status", "partial");
        }

        hostInfo.put("osName", System.getProperty("os.name"));
        hostInfo.put("osArch", System.getProperty("os.arch"));
        hostInfo.put("osVersion", System.getProperty("os.version"));
        hostInfo.put("processors", operatingSystemMXBean.getAvailableProcessors());
        hostInfo.put("systemLoadAverage", operatingSystemMXBean.getSystemLoadAverage());
        return hostInfo;
    }

    /**
     * 汇总 JVM 运行状态。
     *
     * @return JVM指标
     */
    private Map<String, Object> buildJvmInfo() {
        Map<String, Object> jvmInfo = new LinkedHashMap<String, Object>();
        RuntimeMXBean runtimeMXBean = ManagementFactory.getRuntimeMXBean();
        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heapMemoryUsage = memoryMXBean.getHeapMemoryUsage();
        MemoryUsage nonHeapMemoryUsage = memoryMXBean.getNonHeapMemoryUsage();
        Runtime runtime = Runtime.getRuntime();

        jvmInfo.put("javaVersion", System.getProperty("java.version"));
        jvmInfo.put("uptimeMs", runtimeMXBean.getUptime());
        jvmInfo.put("startTime", runtimeMXBean.getStartTime());
        jvmInfo.put("threadCount", threadMXBean.getThreadCount());
        jvmInfo.put("heapUsedBytes", heapMemoryUsage.getUsed());
        jvmInfo.put("heapMaxBytes", heapMemoryUsage.getMax());
        jvmInfo.put("nonHeapUsedBytes", nonHeapMemoryUsage.getUsed());
        jvmInfo.put("jvmFreeMemoryBytes", runtime.freeMemory());
        jvmInfo.put("jvmTotalMemoryBytes", runtime.totalMemory());
        jvmInfo.put("jvmMaxMemoryBytes", runtime.maxMemory());
        jvmInfo.put("status", "up");
        jvmInfo.put("vm", runtimeMXBean.getVmName());
        jvmInfo.put("peak", threadMXBean.getPeakThreadCount());
        jvmInfo.put("daemon", threadMXBean.getDaemonThreadCount());
        jvmInfo.put("loaded", ManagementFactory.getClassLoadingMXBean().getLoadedClassCount());
        jvmInfo.put("collectors", ManagementFactory.getGarbageCollectorMXBeans().stream()
                .map(gc -> Map.of("name", gc.getName(), "count", gc.getCollectionCount(), "ms", gc.getCollectionTime())).toList());
        return jvmInfo;
    }

    /**
     * 采集数据库运行信息。
     *
     * @param details 采集详情
     * @return 数据库指标
     */
    private Map<String, Object> database(boolean details) {
        DataSource source = dataSourceProvider.getIfAvailable();
        if (source == null) {
            return Map.of("status", "not_configured");
        }
        Map<String, Object> info = new LinkedHashMap<>();
        try (Connection connection = source.getConnection()) {
            boolean active = connection.isValid(2);
            info.put("active", active);
            info.put("status", active ? "up" : "down");
            DatabaseMetaData meta = connection.getMetaData();
            info.put("productName", meta.getDatabaseProductName());
            info.put("productVersion", meta.getDatabaseProductVersion());
            info.put("driverName", meta.getDriverName());
            if (details && active) {
                info.put("catalog", connection.getCatalog());
                if ("MySQL".equalsIgnoreCase(meta.getDatabaseProductName())) {
                    MysqlMetrics.collect(connection, info);
                } else {
                    info.put("status", "partial");
                }
            }
        } catch (SQLException | RuntimeException unavailable) {
            info.put("status", "down");
        }
        return info;
    }

    /**
     * 读取 Redis 运行指标。
     *
     * @param details 采集详情
     * @return Redis指标
     */
    private Map<String, Object> redis(boolean details) {
        RedisConnectionFactory factory = redisConnectionFactory.getIfAvailable();
        if (factory == null) {
            return Map.of("status", "not_configured");
        }
        Map<String, Object> info = new LinkedHashMap<>();
        try (RedisConnection connection = factory.getConnection()) {
            info.put("ping", connection.ping());
            if (!"PONG".equals(info.get("ping"))) {
                return Map.of("status", "down");
            }
            info.put("status", "up");
            if (details) {
                Properties stats = connection.serverCommands().info();
                if (stats == null || stats.isEmpty()) {
                    return Map.of("status", "partial");
                }
                for (String key : REDIS_FIELDS) {
                    if (stats.containsKey(key)) {
                        info.put(key, stats.getProperty(key));
                    }
                }
                info.put("spaces", stats.stringPropertyNames().stream().filter(key -> key.matches("db[0-9]+"))
                        .sorted().map(key -> keyspace(key, stats.getProperty(key))).toList());
            }
        } catch (RuntimeException unavailable) {
            info.put("status", info.containsKey("ping") ? "partial" : "down");
        }
        return info;
    }

    /**
     * 监控采集所需的 Redis 字段。
     */
    private static final Set<String> REDIS_FIELDS = Set.of("redis_version", "redis_mode", "os", "arch_bits", "role",
            "uptime_in_seconds", "connected_clients", "maxclients", "blocked_clients", "used_memory", "used_memory_rss",
            "used_memory_peak", "maxmemory", "total_system_memory", "maxmemory_policy", "mem_fragmentation_ratio",
            "total_connections_received", "rejected_connections", "instantaneous_ops_per_sec", "total_commands_processed",
            "keyspace_hits", "keyspace_misses", "expired_keys", "evicted_keys", "instantaneous_input_kbps",
            "instantaneous_output_kbps");

    /**
     * 整理各逻辑库的键空间统计。
     *
     * @param name 配置名称
     * @param value 待处理的值
     * @return 键空间统计
     */
    private Map<String, Object> keyspace(String name, String value) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", name);
        for (String pair : value.split(",")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2 && Set.of("keys", "expires", "avg_ttl").contains(parts[0])) {
                result.put(parts[0], Long.parseLong(parts[1]));
            }
        }
        return result;
    }

    /**
     * 读取配置中心运行情况。
     *
     * @param details 采集详情
     * @return 配置中心状态
     */
    private Map<String, Object> nacos(boolean details) {
        String addresses = environment.getProperty("spring.cloud.nacos.discovery.server-addr",
                environment.getProperty("spring.cloud.nacos.config.server-addr", ""));
        if (addresses.isBlank()) {
            return Map.of("status", "not_configured");
        }
        Map<String, Object> info = new LinkedHashMap<>();
        String[] nodes = addresses.split(",");
        info.put("nodes", nodes.length);
        for (String node : nodes) {
            try (Socket socket = new Socket()) {
                String value = node.trim();
                URI uri = URI.create(value.contains("://") ? value : "tcp://" + value);
                int port = uri.getPort() < 0 ? 8848 : uri.getPort();
                long start = System.nanoTime();
                socket.connect(new InetSocketAddress(uri.getHost(), port), 1500);
                info.put("latency", TimeUnit.NANOSECONDS.toMicros(System.nanoTime() - start) / 1000.0);
                info.put("address", uri.getHost() + ":" + port);
                info.put("status", "up");
                break;
            } catch (IOException | IllegalArgumentException unavailable) {
                info.put("status", "down");
            }
        }
        if (details && "up".equals(info.get("status"))) {
            try {
                List<String> services = discovery.getObject().getServices();
                info.put("count", services.size());
                info.put("services", services.stream().sorted().limit(100).map(name -> Map.of("name", name)).toList());
            } catch (RuntimeException unavailable) {
                info.put("status", "partial");
            }
        }
        return info;
    }
}
