import { tr } from '../composables/translations'
import http from './http'
import { unwrapApiResponse } from './http'
import type { ApiResponse, LoginInfo } from '../types/auth'
import { normalizeLoginInfo } from './auth'

export type PrimitiveValue = string | number | boolean | null | undefined
export type DataRecord = Record<string, PrimitiveValue | PrimitiveValue[]>

export interface PageResult<T> {
  list?: T[]
  result?: T[]
  total?: number
  topTotal?: number
  pageNum?: number
  pageSize?: number
  pages?: number
}

export interface CrudEndpoint {
  pageList: string
  selectById?: string
  add?: string
  update?: string
  delById?: string
  idField?: string
  deleteMode?: 'query' | 'body-list'
}

export interface RoleFunctionAuthRequest {
  orgId: string
  partyCode: string
  funcCodeList: string[]
}

export interface RoleResourceItem {
  funcCode: string
  opType: string
  resourceCode: string
  resourceName?: string
}

export interface RoleResourceAuthRequest {
  orgId: string
  partyCode: string
  resourceList: RoleResourceItem[]
}

export interface UserRoleAuthRequest {
  orgId: string
  userCode: string
  roleCodeList: string[]
}

export interface AuthPartyRecord {
  roleCode: string
  partyCode?: string
}

export async function fetchPage<T extends DataRecord>(
  url: string,
  query: DataRecord,
): Promise<PageResult<T>> {
  const { data } = await http.post<ApiResponse<PageResult<T>>>(url, query)
  const page = unwrapApiResponse<PageResult<T>>(data)
  return {
    ...page,
    list: page.list ?? page.result ?? [],
    total: page.total ?? page.topTotal ?? 0,
  }
}

export async function postRecord(url: string, record: DataRecord): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>(url, record)
  unwrapApiResponse(data)
}

export async function fetchRecord(url: string, idField: string, id: string): Promise<DataRecord> {
  const { data } = await http.get<ApiResponse<DataRecord>>(url, { params: { [idField]: id } })
  return unwrapApiResponse(data, tr('ui.shell.unable.to.load.record'), { requireData: true })
}

export async function deleteById(
  url: string,
  idField: string,
  id: string,
  mode: CrudEndpoint['deleteMode'] = 'query',
): Promise<void> {
  const request = mode === 'body-list'
    ? http.delete<ApiResponse<void>>(url, { data: [id] })
    : http.delete<ApiResponse<void>>(url, { params: { [idField]: id } })
  const { data } = await request
  unwrapApiResponse(data)
}

export async function switchContext(request: { orgId: string }): Promise<LoginInfo> {
  const { data } = await http.post<ApiResponse<LoginInfo>>('/auth/switchContext', request)
  return normalizeLoginInfo(unwrapApiResponse(data, tr('ui.shell.could.not.switch.organizations'), { requireData: true }))
}

export async function fetchAuthFunctions(query: DataRecord): Promise<DataRecord[]> {
  const { data } = await http.post<ApiResponse<DataRecord[]>>('/auth/authFunction/list', query)
  return unwrapApiResponse(data) ?? []
}

export async function saveRoleFunctions(request: RoleFunctionAuthRequest): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/auth/authFunction/saveRoleFunctions', request)
  unwrapApiResponse(data)
}

export async function fetchAuthResources(query: DataRecord): Promise<DataRecord[]> {
  const { data } = await http.post<ApiResponse<DataRecord[]>>('/auth/authResource/list', query)
  return unwrapApiResponse(data) ?? []
}

export async function saveRoleResources(request: RoleResourceAuthRequest): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/auth/authResource/saveRoleResources', request)
  unwrapApiResponse(data)
}

export async function fetchUserRoles(query: DataRecord): Promise<AuthPartyRecord[]> {
  const { data } = await http.post<ApiResponse<AuthPartyRecord[]>>('/auth/authParty/listUserRoles', query)
  return unwrapApiResponse(data) ?? []
}

export async function saveUserRoles(request: UserRoleAuthRequest): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/auth/authParty/saveUserRoles', request)
  unwrapApiResponse(data)
}
