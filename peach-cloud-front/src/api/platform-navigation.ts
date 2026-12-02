import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export type NavigationKind = 'menu' | 'router'
export interface GlobalMenu {
  menuId?: string
  menuCode: string
  menuName: string
  funcId: string
  parentMenuId?: string
  menuUrl?: string
  isLeaf: number
  sortNo: number
  isShow: number
  isDisable: number
  menuIcon?: string
  version?: number
}
export interface GlobalRoute {
  routerId?: string
  routerCode: string
  routerName: string
  funcId: string
  routerUrl: string
  filePath: string
  moduleCode: string
  routerLevel: number
  isCache: number
  isDisable: number
  version?: number
}
export async function fetchGlobalNavigation<T extends GlobalMenu | GlobalRoute>(kind: NavigationKind, query: { pageNum: number; pageSize: number; keyword?: string }) {
  const { data } = await http.post<ApiResponse<{ list: T[]; total: number }>>(`/auth/platform/catalog/${kind}/pageList`, query)
  return unwrapApiResponse(data, '加载全局导航失败', { requireData: true })
}
export async function saveGlobalNavigation(kind: NavigationKind, action: 'add' | 'update', row: GlobalMenu | GlobalRoute) {
  const { data } = await http.post<ApiResponse<void>>(`/auth/platform/catalog/${kind}/${action}`, row)
  unwrapApiResponse(data, '保存全局导航失败')
}
export async function deleteGlobalNavigation(kind: NavigationKind, id: string, version: number) {
  const { data } = await http.delete<ApiResponse<void>>(`/auth/platform/catalog/${kind}/delete`, { params: { id, version } })
  unwrapApiResponse(data, '删除全局导航失败')
}
