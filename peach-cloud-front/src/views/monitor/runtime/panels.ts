import { locale, tr } from '../../../composables/translations'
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

export function localizedPanels(): Record<Section, Panel> {
  return {
    server: {
      title: tr('monitor.server'),
      cards: [['cpuPercent',tr('ui.monitor.cpu.usage'),'percent'],['memory',tr('ui.monitor.memory.usage'),'percent'],['read',tr('ui.monitor.total.read'),'bytes'],['written',tr('ui.monitor.total.written'),'bytes']],
      groups: [
        [tr('ui.monitor.system.information'), [['hostName',tr('ui.monitor.host.name')],['hostAddress',tr('ui.monitor.ip.address')],['osName',tr('ui.monitor.operating.system')],['osVersion',tr('notice.version')],['osArch',tr('ui.monitor.architecture')],['uptime',tr('ui.monitor.uptime'),'duration']]],
        [tr('ui.monitor.cpu.and.memory'), [['cpu',tr('ui.monitor.processor')],['cores',tr('ui.monitor.physical.cores')],['logical',tr('ui.monitor.logical.processors')],['used',tr('ui.monitor.used.memory'),'bytes'],['total',tr('ui.monitor.total.memory'),'bytes'],['processCount',tr('ui.monitor.processes')]]],
        [tr('ui.monitor.network'), [['sent',tr('ui.monitor.total.sent'),'bytes'],['received',tr('ui.monitor.total.received'),'bytes'],['upload',tr('ui.monitor.upload'),'rate'],['download',tr('ui.monitor.download'),'rate']]],
        [tr('ui.monitor.disk.i.o'), [['read',tr('ui.monitor.total.read'),'bytes'],['written',tr('ui.monitor.total.written'),'bytes'],['reads',tr('ui.monitor.read.rate'),'rate'],['writes',tr('ui.monitor.write.rate'),'rate']]],
      ],
      tables: [
        ['volumes',tr('ui.monitor.disks'),[['name',tr('ui.monitor.mount.point')],['type',tr('ui.monitor.file.system')],['total',tr('ui.monitor.capacity'),'bytes'],['free',tr('ui.monitor.available.space'),'bytes']]],
        ['processes',tr('ui.monitor.top.10.processes.by.cpu'),[['pid','PID'],['name',tr('ui.monitor.process')],['cpu',tr('ui.monitor.average.cpu'),'percent'],['rss',tr('ui.monitor.resident.memory'),'bytes'],['state',tr('ui.shell.status')],['start',tr('ui.monitor.started'),'date']]],
      ],
      trend: [tr('ui.monitor.network.traffic'),['upload',tr('ui.monitor.upload'),'rate'],['download',tr('ui.monitor.download'),'rate']],
    },
    redis: {
      title: 'Redis',
      cards: [['used_memory',tr('ui.monitor.used.memory'),'bytes'],['connected_clients',tr('ui.monitor.connected.clients')],['instantaneous_ops_per_sec',tr('ui.monitor.operations.per.second')],['hit',tr('ui.monitor.hit.rate'),'percent']],
      groups: [
        [tr('ui.monitor.general'),[['redis_version',tr('ui.monitor.redis.version')],['redis_mode',tr('ui.monitor.mode')],['role',tr('ui.monitor.role')],['os',tr('ui.monitor.operating.system')],['arch_bits',tr('ui.monitor.architecture.bits')],['uptime_in_seconds',tr('ui.monitor.uptime'),'duration']]],
        [tr('ui.monitor.memory'),[['used_memory_rss',tr('ui.monitor.rss.memory'),'bytes'],['used_memory_peak',tr('ui.monitor.peak.memory'),'bytes'],['memoryLimit',tr('ui.monitor.memory.limit')],['maxmemory_policy',tr('ui.monitor.eviction.policy')],['mem_fragmentation_ratio',tr('ui.monitor.fragmentation.ratio')],['total_system_memory',tr('ui.monitor.system.memory'),'bytes']]],
        [tr('ui.monitor.clients'),[['total_connections_received',tr('ui.monitor.total.connections')],['maxclients',tr('ui.monitor.connection.limit')],['blocked_clients',tr('ui.monitor.blocked.clients')],['rejected_connections',tr('ui.monitor.rejected.connections')]]],
        [tr('ui.monitor.statistics'),[['total_commands_processed',tr('ui.monitor.total.commands')],['keyspace_hits',tr('ui.monitor.hits')],['keyspace_misses',tr('ui.monitor.misses')],['expired_keys',tr('ui.monitor.expired.keys')],['evicted_keys',tr('ui.monitor.evicted.keys')]]],
      ],
      tables: [['spaces',tr('ui.monitor.keyspace'),[['name',tr('ui.monitor.database')],['keys',tr('ui.monitor.keys')],['expires',tr('ui.monitor.expiring.keys')],['avg_ttl',tr('ui.monitor.average.ttl'),'ms']]]],
      trend: [tr('ui.monitor.network.throughput.kb.s'),['instantaneous_input_kbps',tr('ui.monitor.input')],['instantaneous_output_kbps',tr('ui.monitor.output')]],
    },
    database: {
      title: tr('ui.monitor.database'),
      cards: [['usage',tr('ui.monitor.connection.usage'),'percent'],['size',tr('ui.monitor.database.size'),'bytes'],['hit',tr('ui.monitor.buffer.pool.hit.rate'),'percent'],['Threads_running',tr('ui.monitor.running.threads')]],
      groups: [
        [tr('ui.monitor.general'),[['catalog',tr('ui.monitor.database.name')],['productName',tr('ui.monitor.database.type')],['productVersion',tr('notice.version')],['driverName',tr('ui.monitor.driver')],['charset',tr('ui.monitor.character.set')],['zone',tr('ui.monitor.time.zone')]]],
        [tr('ui.monitor.instance.connections'),[['Threads_connected',tr('ui.monitor.current.connections')],['max',tr('ui.monitor.maximum.connections')],['Connections',tr('ui.monitor.connection.attempts')],['Aborted_connects',tr('ui.monitor.failed.connections')],['Uptime',tr('ui.monitor.uptime'),'duration']]],
        [tr('ui.monitor.storage'),[['tableCount',tr('ui.monitor.tables')],['size',tr('ui.monitor.data.and.indexes'),'bytes'],['indexes',tr('ui.monitor.indexes'),'bytes']]],
        [tr('ui.monitor.instance.performance'),[['Queries',tr('ui.monitor.total.queries')],['Slow_queries',tr('ui.monitor.slow.queries')],['Com_commit',tr('ui.monitor.commits')],['Com_rollback',tr('ui.monitor.rollbacks')]]],
      ],
      tables: [['tables',tr('ui.monitor.10.largest.tables.in.this.database'),[['name',tr('ui.monitor.table.name')],['rows',tr('ui.monitor.estimated.rows')],['data',tr('ui.monitor.data'),'bytes'],['index',tr('ui.monitor.indexes'),'bytes'],['size',tr('ui.monitor.total'),'bytes']]]],
      trend: [tr('ui.monitor.connection.trend'),['Threads_connected',tr('ui.monitor.connections')],['Threads_running',tr('ui.monitor.running.threads')]],
    },
    rocketmq: {
      title: 'RocketMQ',
      cards: [['clusters',tr('ui.monitor.clusters')],['count',tr('ui.monitor.broker.groups')],['topics',tr('ui.monitor.topics')],['in',tr('ui.monitor.sample.write.tps')]],
      groups: [[tr('ui.monitor.primary.throughput'),[['in',tr('ui.monitor.write.tps')],['out',tr('ui.monitor.transfer.tps')]]]],
      tables: [['brokers',tr('ui.monitor.broker.status.up.to.4.groups'),[['cluster',tr('ui.monitor.cluster')],['name','Broker'],['version',tr('notice.version')],['replicas',tr('ui.monitor.nodes')],['in',tr('ui.monitor.write.tps')],['out',tr('ui.monitor.transfer.tps')],['messages',tr('ui.monitor.messages.written')],['bytes',tr('ui.monitor.bytes.written'),'bytes'],['disk',tr('ui.monitor.log.disk.usage')]]]],
      trend: [tr('ui.monitor.sampled.primary.throughput'),['in',tr('ui.monitor.write.tps')],['out',tr('ui.monitor.transfer.tps')]],
    },
    jvm: {
      title: 'JVM',
      cards: [['memory',tr('ui.monitor.heap.usage'),'percent'],['heapUsedBytes',tr('ui.monitor.used.heap'),'bytes'],['threadCount',tr('ui.monitor.active.threads')],['loaded',tr('ui.monitor.loaded.classes')]],
      groups: [
        [tr('ui.monitor.virtual.machine'),[['vm',tr('ui.monitor.vm.name')],['javaVersion',tr('ui.monitor.java.version')],['startTime',tr('ui.monitor.started'),'date'],['uptime',tr('ui.monitor.uptime'),'duration'],['peak',tr('ui.monitor.peak.threads')],['daemon',tr('ui.monitor.daemon.threads')]]],
        [tr('ui.monitor.memory'),[['heapMaxBytes',tr('ui.monitor.max.heap'),'bytes'],['jvmTotalMemoryBytes',tr('ui.monitor.allocated.heap'),'bytes'],['jvmFreeMemoryBytes',tr('ui.monitor.free.heap'),'bytes'],['nonHeapUsedBytes',tr('ui.monitor.non.heap.memory'),'bytes']]],
      ],
      tables: [['collectors',tr('ui.monitor.garbage.collection'),[['name',tr('ui.monitor.collector')],['count',tr('ui.monitor.total.count')],['ms',tr('ui.monitor.total.duration'),'ms']]]],
      trend: [tr('ui.monitor.memory.usage.trend'),['heapUsedBytes',tr('ui.monitor.heap'),'bytes'],['nonHeapUsedBytes',tr('ui.monitor.non.heap'),'bytes']],
    },
    nacos: {
      title: 'Nacos',
      cards: [['nodes',tr('ui.monitor.configured.nodes')],['count',tr('ui.monitor.discovered.services')],['latency',tr('ui.monitor.tcp.connection.time'),'ms'],['address',tr('ui.monitor.reachable.nodes')]],
      groups: [[tr('ui.monitor.registry'),[['address',tr('ui.monitor.probe.address')],['latency',tr('ui.monitor.tcp.connection.time'),'ms'],['nodes',tr('ui.monitor.configured.node.count')]]]],
      tables: [['services',tr('ui.monitor.services.in.this.namespace.up.to.100'),[['name',tr('ui.monitor.service.name')]]]],
      trend: [tr('ui.monitor.service.discovery.trend'),['count',tr('ui.monitor.services')],['nodes',tr('ui.monitor.configured.node.count')]],
    },
  }
}

export function numeric(value: unknown) {
  if (typeof value === 'number' || (typeof value === 'string' && value.trim())) return Number(value)
  return NaN
}

export function format(value: unknown, unit?: Unit) {
  const n = numeric(value)
  if (!unit && typeof value === 'string' && !Number.isFinite(n)) return value || '—'
  if (!Number.isFinite(n) || n < 0) return '—'
  if (unit === 'date') return new Date(n).toLocaleString(locale.value.replace('_', '-'), { hour12: false })
  if (unit === 'duration') return Math.floor(n/86400)+tr('ui.monitor.days')+Math.floor(n/3600%24)+tr('ui.monitor.hours')+Math.floor(n/60%60)+tr('ui.monitor.min')
  if (unit === 'bytes' || unit === 'rate') {
    const i = Math.min(5, Math.floor(Math.log2(Math.max(1,n))/10))
    return +(n/1024**i).toFixed(2)+' '+['B','KB','MB','GB','TB','PB'][i]+(unit === 'rate' ? '/s' : '')
  }
  return n.toLocaleString(locale.value.replace('_', '-'), { maximumFractionDigits: 2 }) + (unit === 'percent' ? '%' : unit === 'ms' ? ' ms' : '')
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
    if (n('maxmemory') === 0) data.maxmemory = tr('ui.monitor.unlimited')
    data.memoryLimit = n('maxmemory') === 0 ? tr('ui.monitor.unlimited') : format(raw.maxmemory,'bytes')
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
