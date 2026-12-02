import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export interface Member {
  administrator: boolean
  memberId: string
  userId: string
  userCode: string
  userName: string
  memberType: string
  status: string
  version: number
  mobilePhone?: string
  workEmail?: string
  orgIds?: string[]
  invitationDeliveryState?: 'PENDING' | 'RUNNING' | 'SENT' | 'FAILED'
}

export interface MemberCommand {
  memberId?: string
  version?: number
  userCode?: string
  invitationEmail?: string
  status?: string
  orgIds?: string[]
  defaultOrgId?: string
  mobilePhone?: string
  workEmail?: string
}

export async function fetchMembers(query: { pageNum: number; pageSize: number; keyword?: string }): Promise<{ list: Member[]; total: number }> {
  const { data } = await http.post<ApiResponse<{ list: Member[]; total: number }>>('/auth/member/pageList', query)
  return unwrapApiResponse(data, '成员加载失败', { requireData: true })
}

export async function changeMember(action: 'invite' | 'resend' | 'status' | 'update' | 'organizations' | 'administrator', request: MemberCommand): Promise<void> {
  const { data } = await http.post<ApiResponse<unknown>>(`/auth/member/${action}`, request)
  unwrapApiResponse(data, '成员操作失败，请刷新后重试')
}

export async function revealMember(request: { memberId: string; fieldCodes: string[]; reasonCode: string }): Promise<Record<string, string | null>> {
  const { data } = await http.post<ApiResponse<Record<string, string | null>>>('/auth/member/reveal', request, {
    headers: { 'Cache-Control': 'no-store' },
  })
  return unwrapApiResponse(data, '未获得明文查看许可或审计未成功', { requireData: true })
}
