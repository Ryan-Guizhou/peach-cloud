import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'
import type { OrganizationMode, Tenant } from './tenant'

export async function fetchTenantProfile(): Promise<Tenant> {
  const { data } = await http.get<ApiResponse<Tenant>>('/auth/tenant/profile/get')
  return unwrapApiResponse(data, '加载企业资料失败', { requireData: true })
}

export async function updateTenantProfile(input: { version: number; tenantName: string; description?: string | null }) {
  const { data } = await http.post<ApiResponse<void>>('/auth/tenant/profile/update', input)
  unwrapApiResponse(data, '更新企业资料失败')
}

export async function changeOrganizationMode(version: number, orgMode: OrganizationMode) {
  const { data } = await http.post<ApiResponse<void>>('/auth/tenant/profile/organizationMode', { version, orgMode, confirmed: true })
  unwrapApiResponse(data, '组织模式迁移失败')
}
