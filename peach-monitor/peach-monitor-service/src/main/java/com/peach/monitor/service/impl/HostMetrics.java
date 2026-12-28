package com.peach.monitor.service.impl;

import com.sun.management.OperatingSystemMXBean;
import oshi.SystemInfo;
import oshi.hardware.HWDiskStore;
import oshi.hardware.NetworkIF;
import oshi.software.os.OperatingSystem;

import java.lang.management.ManagementFactory;
import java.util.Map;

/**
 * 采集监控服务所在主机的资源计数，不读取进程参数。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/25 00:00
 */
final class HostMetrics {

    /**
     * 采集主机指标的系统信息入口。
     */
    private static final SystemInfo SYSTEM = new SystemInfo();

    private HostMetrics() {
    }

    /**
     * 采集主机资源指标。
     *
     * @param info 运行信息
     */
    static void collect(Map<String, Object> info) {
        var hardware = SYSTEM.getHardware();
        var os = SYSTEM.getOperatingSystem();
        var cpu = hardware.getProcessor();
        info.put("cpu", cpu.getProcessorIdentifier().getName());
        info.put("cores", cpu.getPhysicalProcessorCount());
        info.put("logical", cpu.getLogicalProcessorCount());
        if (ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean bean) {
            double load = bean.getCpuLoad();
            if (load >= 0) {
                info.put("cpuPercent", load * 100);
            }
        }
        var memory = hardware.getMemory();
        info.put("total", memory.getTotal());
        info.put("used", memory.getTotal() - memory.getAvailable());
        info.put("uptime", os.getSystemUptime());
        info.put("processCount", os.getProcessCount());
        var disks = hardware.getDiskStores();
        if (!disks.isEmpty()) {
            info.put("read", disks.stream().mapToLong(HWDiskStore::getReadBytes).sum());
            info.put("written", disks.stream().mapToLong(HWDiskStore::getWriteBytes).sum());
        }
        var networks = hardware.getNetworkIFs();
        if (!networks.isEmpty()) {
            info.put("sent", networks.stream().mapToLong(NetworkIF::getBytesSent).sum());
            info.put("received", networks.stream().mapToLong(NetworkIF::getBytesRecv).sum());
        }
        info.put("volumes", os.getFileSystem().getFileStores(true).stream().limit(32)
                .map(disk -> Map.of("name", disk.getMount(), "type", disk.getType(),
                        "total", disk.getTotalSpace(), "free", disk.getUsableSpace())).toList());
        info.put("processes", os.getProcesses(OperatingSystem.ProcessFiltering.ALL_PROCESSES,
                        OperatingSystem.ProcessSorting.CPU_DESC, 10).stream()
                .map(p -> Map.of("pid", p.getProcessID(), "name", p.getName(), "state", p.getState().name(),
                        "cpu", p.getProcessCpuLoadCumulative() * 100 / cpu.getLogicalProcessorCount(),
                        "rss", p.getResidentSetSize(), "start", p.getStartTime())).toList());
    }
}
