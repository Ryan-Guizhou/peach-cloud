import { tr } from '../composables/translations'
import http from './http'
import { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export type Metrics = Record<string, unknown>
export type Section = 'server' | 'redis' | 'database' | 'rocketmq' | 'jvm' | 'nacos'

interface Snapshot {
  timestamp: number
  hostInfo?: Metrics
  databaseInfo?: Metrics
  jvmInfo?: Metrics
  middlewareInfo?: Record<string, Metrics>
}

export async function fetchRuntimeSnapshot(section: Section, signal: AbortSignal): Promise<Snapshot> {
  const { data } = await http.get<ApiResponse<Snapshot>>('/monitor/snapshot', { params: { section }, signal })
  return unwrapApiResponse(data, tr('ui.monitor.failed.to.load.monitoring.snapshot'), { requireData: true })
}
