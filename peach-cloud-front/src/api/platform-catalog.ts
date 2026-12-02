import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export type CatalogScope = 'PLATFORM' | 'TENANT' | 'SHARED'
export type CatalogKind = 'function' | 'resource'
export interface CatalogFlags {
  isGrantable: number
  isRequired: number
  isDisable: number
  version?: number
}
export interface GlobalFunction extends CatalogFlags {
  funcId?: string
  funcCode: string
  funcName: string
  funcDesc?: string
  parentFuncId?: string
  funcScope: CatalogScope
}
export interface GlobalResource extends CatalogFlags {
  resourceId?: string
  funcId: string
  funcCode?: string
  resourceType: 'API' | 'BUTTON' | 'FIELD'
  resourceCode: string
  resourceName: string
  resourceScope: CatalogScope
  isPrivileged: number
}
export interface CatalogQuery {
  pageNum: number
  pageSize: number
  keyword?: string
  scope?: CatalogScope
  funcId?: string
}

export async function fetchCatalog<T extends GlobalFunction | GlobalResource>(kind: CatalogKind, query: CatalogQuery) {
  const { data } = await http.post<ApiResponse<{ list: T[]; total: number }>>(`/auth/platform/catalog/${kind}/pageList`, query)
  return unwrapApiResponse(data, '加载目录失败', { requireData: true })
}

export async function saveCatalog(kind: CatalogKind, action: 'add' | 'update', row: GlobalFunction | GlobalResource) {
  const { data } = await http.post<ApiResponse<void>>(`/auth/platform/catalog/${kind}/${action}`, row)
  unwrapApiResponse(data, '保存定义失败')
}

export async function deleteCatalog(kind: CatalogKind, id: string, version: number) {
  const { data } = await http.delete<ApiResponse<void>>(`/auth/platform/catalog/${kind}/delete`, { params: { id, version } })
  unwrapApiResponse(data, '删除定义失败')
}
