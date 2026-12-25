import type { Metrics, Section } from '../../../api/monitor'

type Unit = 'bytes' | 'percent' | 'duration' | 'date' | 'ms' | 'rate' | 'number'
type Field = [key: string, title: string, unit?: Unit]
interface Panel {
  title: string
  cards: Field[]
  groups: [string, Field[]][]
  tables: [string, string, Field[]][]
  trend: [string, Field, Field]
}

export const panels: Record<Section, Panel> = {
  server: {
    title: 'Server',
    cards: [['cpuPercent','CPU 使用率','percent'],['memory','内存使用率','percent'],['read','累计读取','bytes'],['written','累计写入','bytes']],
    groups: [
      ['系统信息', [['hostName','主机名'],['hostAddress','IP 地址'],['osName','操作系统'],['osVersion','版本'],['osArch','架构'],['uptime','运行时间','duration']]],
      ['CPU 与内存', [['cpu','处理器'],['cores','物理核心'],['logical','逻辑处理器'],['used','已用内存','bytes'],['total','总内存','bytes'],['processCount','进程数']]],
      ['网络信息', [['sent','累计发送','bytes'],['received','累计接收','bytes'],['upload','上传','rate'],['download','下载','rate']]],
      ['磁盘 I/O', [['read','累计读取','bytes'],['written','累计写入','bytes'],['reads','读取速度','rate'],['writes','写入速度','rate']]],
    ],
    tables: [
      ['volumes','磁盘信息',[['name','挂载点'],['type','文件系统'],['total','总容量','bytes'],['free','可用空间','bytes']]],
      ['processes','CPU 占用前 10 个进程',[['pid','PID'],['name','进程名'],['cpu','平均 CPU','percent'],['rss','常驻内存','bytes'],['state','状态'],['start','启动时间','date']]],
    ],
    trend: ['网络流量趋势',['upload','上传','rate'],['download','下载','rate']],
  },
  redis: {
    title: 'Redis',
    cards: [['used_memory','已用内存','bytes'],['connected_clients','连接客户端'],['instantaneous_ops_per_sec','每秒操作数'],['hit','命中率','percent']],
    groups: [
      ['基本信息',[['redis_version','Redis 版本'],['redis_mode','运行模式'],['role','角色'],['os','操作系统'],['arch_bits','架构位数'],['uptime_in_seconds','运行时间','duration']]],
      ['内存信息',[['used_memory_rss','RSS 内存','bytes'],['used_memory_peak','内存峰值','bytes'],['memoryLimit','内存限制'],['maxmemory_policy','淘汰策略'],['mem_fragmentation_ratio','碎片率'],['total_system_memory','系统内存','bytes']]],
      ['客户端',[['total_connections_received','累计连接'],['maxclients','连接上限'],['blocked_clients','阻塞客户端'],['rejected_connections','拒绝连接']]],
      ['统计信息',[['total_commands_processed','总命令数'],['keyspace_hits','命中次数'],['keyspace_misses','未命中次数'],['expired_keys','过期键'],['evicted_keys','淘汰键']]],
    ],
    tables: [['spaces','键空间',[['name','数据库'],['keys','键数量'],['expires','已设过期时间'],['avg_ttl','平均 TTL','ms']]]],
    trend: ['网络吞吐量（KB/s）',['instantaneous_input_kbps','输入'],['instantaneous_output_kbps','输出']],
  },
  database: {
    title: '数据库',
    cards: [['usage','连接使用率','percent'],['size','当前库大小','bytes'],['hit','缓冲池命中率','percent'],['Threads_running','运行线程']],
    groups: [
      ['基本信息',[['catalog','数据库名'],['productName','数据库类型'],['productVersion','版本'],['driverName','驱动'],['charset','字符集'],['zone','时区']]],
      ['实例连接',[['Threads_connected','当前连接'],['max','最大连接'],['Connections','累计连接尝试'],['Aborted_connects','失败连接'],['Uptime','运行时间','duration']]],
      ['存储信息',[['tableCount','表数量'],['size','数据和索引','bytes'],['indexes','索引','bytes']]],
      ['实例性能',[['Queries','累计查询'],['Slow_queries','慢查询'],['Com_commit','提交命令'],['Com_rollback','回滚命令']]],
    ],
    tables: [['tables','当前库容量前 10 张表',[['name','表名'],['rows','估算行数'],['data','数据','bytes'],['index','索引','bytes'],['size','合计','bytes']]]],
    trend: ['连接趋势',['Threads_connected','连接数'],['Threads_running','运行线程']],
  },
  rocketmq: {
    title: 'RocketMQ',
    cards: [['clusters','集群数'],['count','Broker 组'],['topics','主题数'],['in','采样写入 TPS']],
    groups: [['主节点吞吐量',[['in','写入 TPS'],['out','传输 TPS']]]],
    tables: [['brokers','Broker 状态（最多 4 组）',[['cluster','集群'],['name','Broker'],['version','版本'],['replicas','节点数'],['in','写入 TPS'],['out','传输 TPS'],['messages','累计写入条数'],['bytes','累计写入量','bytes'],['disk','日志盘占用比']]]],
    trend: ['采样主节点吞吐趋势',['in','写入 TPS'],['out','传输 TPS']],
  },
  jvm: {
    title: 'JVM',
    cards: [['memory','堆使用率','percent'],['heapUsedBytes','已用堆','bytes'],['threadCount','活动线程'],['loaded','已加载类']],
    groups: [
      ['虚拟机',[['vm','虚拟机名称'],['javaVersion','Java 版本'],['startTime','启动时间','date'],['uptime','运行时间','duration'],['peak','峰值线程'],['daemon','守护线程']]],
      ['内存信息',[['heapMaxBytes','最大堆','bytes'],['jvmTotalMemoryBytes','已分配堆','bytes'],['jvmFreeMemoryBytes','空闲堆','bytes'],['nonHeapUsedBytes','非堆内存','bytes']]],
    ],
    tables: [['collectors','垃圾回收',[['name','收集器'],['count','累计次数'],['ms','累计耗时','ms']]]],
    trend: ['内存使用趋势',['heapUsedBytes','堆','bytes'],['nonHeapUsedBytes','非堆','bytes']],
  },
  nacos: {
    title: 'Nacos',
    cards: [['nodes','配置节点'],['count','发现服务数'],['latency','TCP 连接耗时','ms'],['address','可达节点']],
    groups: [['注册中心',[['address','本次探测地址'],['latency','TCP 连接耗时','ms'],['nodes','配置节点数']]]],
    tables: [['services','当前注册空间的服务（最多 100 项）',[['name','服务名称']]]],
    trend: ['服务发现趋势',['count','服务数'],['nodes','配置节点数']],
  },
}

export function numeric(value: unknown) {
  if (typeof value === 'number' || (typeof value === 'string' && value.trim())) return Number(value)
  return NaN
}

export function format(value: unknown, unit?: Unit) {
  const n = numeric(value)
  if (!unit && typeof value === 'string' && !Number.isFinite(n)) return value || '—'
  if (!Number.isFinite(n) || n < 0) return '—'
  if (unit === 'date') return new Date(n).toLocaleString('zh-CN', { hour12: false })
  if (unit === 'duration') return Math.floor(n/86400)+' 天 '+Math.floor(n/3600%24)+' 小时 '+Math.floor(n/60%60)+' 分'
  if (unit === 'bytes' || unit === 'rate') {
    const i = Math.min(5, Math.floor(Math.log2(Math.max(1,n))/10))
    return +(n/1024**i).toFixed(2)+' '+['B','KB','MB','GB','TB','PB'][i]+(unit === 'rate' ? '/s' : '')
  }
  return n.toLocaleString('zh-CN', { maximumFractionDigits: 2 }) + (unit === 'percent' ? '%' : unit === 'ms' ? ' ms' : '')
}

export interface Sample { time: number; data: Metrics }
export function sample(key: Section, time: number, raw: Metrics, previous?: Sample): Sample {
  const data = { ...raw }
  const n = (k: string) => numeric(raw[k])
  const percent = (a: number, b: number) => b > 0 ? 100*a/b : NaN
  if (key === 'server') {
    data.memory = percent(n('used'), n('total'))
    if (previous && time > previous.time && raw.hostName === previous.data.hostName && n('uptime') >= numeric(previous.data.uptime)) {
      for (const [rate, counter] of Object.entries({ upload:'sent', download:'received', reads:'read', writes:'written' })) {
        data[rate] = (n(counter)-numeric(previous.data[counter]))*1000/(time-previous.time)
      }
    }
  } else if (key === 'redis') {
    data.hit = percent(n('keyspace_hits'), n('keyspace_hits') + n('keyspace_misses'))
    if (n('maxmemory') === 0) data.maxmemory = '无限制'
    data.memoryLimit = n('maxmemory') === 0 ? '无限制' : format(raw.maxmemory,'bytes')
  } else if (key === 'database') {
    data.usage = percent(n('Threads_connected'), n('max'))
    data.hit = 100 - percent(n('Innodb_buffer_pool_reads'), n('Innodb_buffer_pool_read_requests'))
  } else if (key === 'jvm') {
    data.memory = percent(n('heapUsedBytes'), n('heapMaxBytes'))
    data.uptime = n('uptimeMs')/1000
  } else if (key === 'rocketmq' && Array.isArray(data.brokers) && data.brokers.length) {
    for (const field of ['in','out']) data[field] = data.brokers.reduce((sum, row) => sum + numeric(row[field]), 0)
  }
  return { time, data }
}
