import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'
import type { GlobalResource } from './platform-catalog'

export interface PlatformRole {
  roleId: string
  roleCode: string
  roleName: string
  roleType: string
  roleKey?: string
  version: number
}
export interface PlatformRoleCommand {
  roleId?: string
  version?: number
  roleName: string
  resourceIds: string[]
  userIds: string[]
  targetTenantIds: string[]
}
export interface PlatformRoleWorkspace {
  role?: PlatformRole
  resources: GlobalResource[]
  resourceIds: string[]
  userIds: string[]
  targetTenantIds: string[]
}

export async function fetchPlatformRoles(pageNum: number, pageSize: number, signal?: AbortSignal) {
  const { data } = await http.post<ApiResponse<{ list: PlatformRole[]; total: number }>>('/auth/platform/role/pageList', undefined, { params: { pageNum, pageSize }, signal })
  return unwrapApiResponse(data, '加载平台角色失败', { requireData: true })
}
export async function fetchPlatformRole(roleId?: string, signal?: AbortSignal) {
  const { data } = await http.get<ApiResponse<PlatformRoleWorkspace>>('/auth/platform/role/selectById', { params: { roleId }, signal })
  return unwrapApiResponse(data, '加载平台角色配置失败', { requireData: true })
}
export async function savePlatformRole(command: PlatformRoleCommand) {
  const { data } = await http.post<ApiResponse<void>>('/auth/platform/role/save', command)
  unwrapApiResponse(data, '保存平台角色失败')
}
export async function deletePlatformRole(roleId: string, version: number) {
  const { data } = await http.delete<ApiResponse<void>>('/auth/platform/role/delete', { params: { roleId, version } })
  unwrapApiResponse(data, '撤销平台角色失败')
}
