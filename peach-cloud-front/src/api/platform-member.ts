import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export interface PlatformMember {
  id: string
  userId: string
  userCode: string
  userName?: string
  status: 'ENABLE' | 'DISABLE'
  version: number
  joinTime?: string
}

export async function fetchPlatformMembers(query: { pageNum: number; pageSize: number; keyword?: string }): Promise<{ list: PlatformMember[]; total: number }> {
  const { data } = await http.post<ApiResponse<{ list: PlatformMember[]; total: number }>>('/auth/platform/member/pageList', query)
  return unwrapApiResponse(data, '加载平台成员失败', { requireData: true })
}

export async function appointPlatformSuperAdmin(username: string): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/auth/platform/member/appoint', { username })
  unwrapApiResponse(data, '平台超管任命失败')
}

export async function changePlatformMemberStatus(member: PlatformMember, enabled: boolean): Promise<void> {
  const { data } = await http.post<ApiResponse<void>>('/auth/platform/member/status', {
    userId: member.userId, version: member.version, enabled,
  })
  unwrapApiResponse(data, '平台成员状态更新失败')
}
