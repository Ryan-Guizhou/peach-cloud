import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export type TenantStatus = 'PENDING' | 'ACTIVE' | 'SUSPENDED' | 'CLOSED'

export type OrganizationMode = 'NONE' | 'FLAT' | 'TREE'

export interface TenantInitTask {
  id: string
  taskCode: string
  taskName: string
  taskSeq: number
  status: string
  retryCount?: number
  maxRetry?: number
  nextRetryTime?: string
  endTime?: string
  errorCode?: string
}

export interface TenantSave {
  tenantCode: string
  tenantName: string
  tenantType: string
  orgMode?: OrganizationMode
  ownerUserCode?: string
  ownerEmail?: string
  description?: string | null
  contactName?: string | null
  contactPhone?: string | null
  contactEmail?: string | null
}

export interface Tenant extends TenantSave {
  id: string
  tenantId: string
  status: TenantStatus
  initStatus?: string
  rootOrgId?: string
  contactPhoneMasked?: string
  contactEmailMasked?: string
  initTasks?: TenantInitTask[]
  version: number
  activatedTime?: string | null
  closedAt?: string | null
  createTime?: string | null
  modifyTime?: string | null
}

export interface TenantQuery {
  pageNum: number
  pageSize: number
  keyword?: string
  status?: TenantStatus
  tenantType?: string
}

export async function fetchTenants(query: TenantQuery, signal?: AbortSignal): Promise<{ list: Tenant[]; total: number }> {
  const { data } = await http.post<ApiResponse<{ list: Tenant[]; total: number }>>('/auth/platform/tenant/pageList', query, { signal })
  return unwrapApiResponse(data, '加载租户失败', { requireData: true })
}

export async function fetchTenant(id: string): Promise<Tenant> {
  const { data } = await http.get<ApiResponse<Tenant>>('/auth/platform/tenant/selectById', { params: { id } })
  return unwrapApiResponse(data, '加载租户详情失败', { requireData: true })
}

export async function saveTenant(payload: TenantSave, identity?: { id: string; version: number }): Promise<void> {
  const { ownerUserCode, ownerEmail, ...details } = payload
  if (identity && !details.contactPhone) delete details.contactPhone
  if (identity && !details.contactEmail) delete details.contactEmail
  const body = identity ? { ...details, ...identity } : { ...details, ownerUserCode: ownerUserCode?.trim(), ownerEmail: ownerEmail?.trim() }
  const { data } = await http.post<ApiResponse<void>>(`/auth/platform/tenant/${identity ? 'update' : 'add'}`, body)
  unwrapApiResponse(data)
}

export async function changeTenantStatus(tenant: Tenant, status: TenantStatus): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/auth/platform/tenant/status', { id: tenant.id, version: tenant.version, status })
  unwrapApiResponse(data)
}

export async function deleteTenant(tenant: Tenant): Promise<void> {
  const { data } = await http.delete<ApiResponse<void>>('/auth/platform/tenant/delete', { params: { id: tenant.id, version: tenant.version } })
  unwrapApiResponse(data)
}
