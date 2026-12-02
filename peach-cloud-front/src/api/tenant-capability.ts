import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export type CapabilityKind = 'FUNCTION' | 'RESOURCE'
export type CapabilityState = 'ENABLED' | 'DISABLED' | 'REVOKED'

export interface TenantCapability {
  definitionId: string
  definitionCode: string
  definitionName: string
  parentDefinitionId?: string
  definitionScope?: string
  resourceType?: string
  definitionTenantId?: string
  isGrantable?: number
  isRequired?: number
  isPrivileged?: number
  isDisable?: number
  isDelete?: number
  entitlementId?: string
  state?: CapabilityState
  version?: number
  grantSource?: string
  startTime?: string
  endTime?: string
  grantTime?: string
  entitlementDeleted?: number
}

export async function fetchTenantCapabilities(query: { tenantId: string; kind: CapabilityKind; keyword?: string; pageNum: number; pageSize: number }, signal?: AbortSignal) {
  const { data } = await http.post<ApiResponse<{ list: TenantCapability[]; total: number }>>('/auth/platform/tenant/capability/pageList', query, { signal })
  return unwrapApiResponse(data, '加载租户能力失败', { requireData: true })
}

export async function changeTenantCapability(tenantId: string, kind: CapabilityKind, definition: TenantCapability, state: CapabilityState) {
  const { data } = await http.post<ApiResponse<void>>('/auth/platform/tenant/capability/status', {
    tenantId, kind, definitionId: definition.definitionId, version: definition.version, state,
  })
  unwrapApiResponse(data, '能力变更失败')
}

export async function changeSensitiveTenantCapability(tenantId: string, definition: TenantCapability, state: CapabilityState, reasonCode: string, endTime: string) {
  const { data } = await http.post<ApiResponse<void>>('/auth/platform/tenant/capability/sensitive', {
    tenantId, kind: 'RESOURCE', definitionId: definition.definitionId, version: definition.version, state, reasonCode, endTime,
  })
  unwrapApiResponse(data, '敏感能力开通变更失败')
}
