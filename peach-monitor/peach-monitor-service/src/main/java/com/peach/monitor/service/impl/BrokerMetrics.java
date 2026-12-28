package com.peach.monitor.service.impl;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.apache.rocketmq.remoting.protocol.route.BrokerData;
import org.apache.rocketmq.tools.admin.DefaultMQAdminExt;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 复用只读管理客户端，按需读取主节点运行统计。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 00:00
 */
@Component
@RequiredArgsConstructor
final class BrokerMetrics {

    private final Environment environment;
    private DefaultMQAdminExt client;
    private final ReentrantLock lock = new ReentrantLock();

    /**
     * 读取当前 Broker 运行统计，客户端生命周期由同一把锁保护。
     *
     * @return 监控快照
     */
    Map<String, Object> read() {
        lock.lock();
        try {
            return readLocked();
        } finally {
            lock.unlock();
        }
    }

    /**
     * 在已持锁的前提下访问管理客户端。
     *
     * @return 监控快照
     */
    private Map<String, Object> readLocked() {
        String address = environment.getProperty("rocketmq.name-server", environment.getProperty("ROCKETMQ_NAME_SERVER", ""));
        if (address.isBlank()) {
            return Map.of("status", "not_configured");
        }
        Map<String, Object> info = new LinkedHashMap<>();
        try {
            if (client == null || !address.equals(client.getNamesrvAddr())) {
                close();
                client = new DefaultMQAdminExt(1500L);
                client.setNamesrvAddr(address);
                client.setInstanceName("monitor-" + UUID.randomUUID());
                client.start();
            }
            var cluster = client.examineBrokerClusterInfo();
            var brokers = cluster.getBrokerAddrTable();
            info.put("clusters", cluster.getClusterAddrTable().size());
            info.put("count", brokers.size());
            info.put("status", brokers.size() > 4 ? "partial" : "up");
            try {
                info.put("topics", client.fetchAllTopicList().getTopicList().size());
            } catch (InterruptedException interrupted) {
                throw interrupted;
            } catch (Exception unavailable) {
                info.put("status", "partial");
            }
            var rows = new ArrayList<Map<String, Object>>();
            info.put("brokers", rows);
            for (var broker : brokers.values().stream().sorted(Comparator.comparing(BrokerData::getBrokerName)).limit(4).toList()) {
                String master = broker.getBrokerAddrs().get(0L);
                Map<String, Object> row = new LinkedHashMap<>();
                rows.add(row);
                row.put("name", broker.getBrokerName());
                row.put("cluster", broker.getCluster());
                row.put("replicas", broker.getBrokerAddrs().size());
                if (master == null) {
                    info.put("status", "partial");
                    continue;
                }
                try {
                    var stats = client.fetchBrokerRuntimeStats(master).getTable();
                    row.put("version", stats.get("brokerVersionDesc"));
                    row.put("in", first(stats.get("putTps")));
                    row.put("out", first(stats.getOrDefault("getTransferredTps", stats.get("getTransferedTps"))));
                    row.put("messages", stats.get("putMessageTimesTotal"));
                    row.put("bytes", stats.get("putMessageSizeTotal"));
                    row.put("disk", stats.get("commitLogDiskRatio"));
                    if (row.get("in") == null || row.get("out") == null) {
                        info.put("status", "partial");
                    }
                } catch (InterruptedException interrupted) {
                    throw interrupted;
                } catch (Exception unavailable) {
                    info.put("status", "partial");
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            info.put("status", "down");
        } catch (Exception unavailable) {
            info.put("status", info.isEmpty() ? "down" : "partial");
            if ("down".equals(info.get("status"))) {
                close();
            }
        }
        return info;
    }

    private String first(String values) {
        return values == null ? null : values.trim().split("\\s+")[0];
    }

    @PreDestroy
    /**
     * 关闭管理客户端并释放连接。
     */
    void close() {
        lock.lock();
        try {
            if (client != null) {
                client.shutdown();
                client = null;
            }
        } finally {
            lock.unlock();
        }
    }
}
