import { tr } from '../composables/translations'
import http, { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'

export interface SettingPage<T> { result: T[]; total: number }
export interface NoticeDraft {
  id: string; noticeCode: string; titleMessageKey?: string; contentMessageKey?: string
  titleZh?: string; contentZh?: string; titleEn?: string; contentEn?: string
  noticeType: string; priority: number; publishStatus: string; effectiveFrom?: string; effectiveTo?: string
  readCount?: number; recipientCount?: number
}
export interface NoticePublication {
  id: string; noticeId: string; orgId: string; version: number; publishStatus: string; title: string; content?: string; summary?: string
  effectiveFrom?: string; effectiveTo?: string; readTime?: string; recipientCount: number; readCount: number
  uniqueRecipientCount: number; uniqueReadCount: number
}
export interface NoticeRecipient { userId: string; userName?: string; orgId: string; readTime?: string }
export interface SettingOption { value: string; label: string; orgId: string }
export async function settingPost<T>(url: string, body: unknown, signal?: AbortSignal): Promise<T> {
  const { data } = await http.post<ApiResponse<T>>(url, body, { signal })
  return unwrapApiResponse(data, tr('ui.setting.operation.failed'))
}
export async function settingGet<T>(url: string, params?: Record<string, string>, signal?: AbortSignal): Promise<T> {
  const { data } = await http.get<ApiResponse<T>>(url, { params, signal })
  return unwrapApiResponse(data, tr('ui.setting.query.failed'), { requireData: true })
}
