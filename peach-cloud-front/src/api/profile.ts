import { tr } from '../composables/translations'
import http from './http'
import { unwrapApiResponse } from './http'
import type { ApiResponse } from '../types/auth'
import type { AvatarHistoryItem, UserProfile, UserProfileUpdateRequest } from '../types/profile'

export async function fetchCurrentProfile(): Promise<UserProfile> {
  const { data } = await http.get<ApiResponse<UserProfile>>('/auth/profile')
  return unwrapApiResponse(data, tr('ui.profile.could.not.load.profile'), { requireData: true })
}

export async function updateCurrentProfile(request: UserProfileUpdateRequest): Promise<UserProfile> {
  const { data } = await http.post<ApiResponse<UserProfile>>('/auth/profile/basic', request)
  return unwrapApiResponse(data, tr('ui.profile.could.not.save.profile'), { requireData: true })
}

export async function uploadProfileAvatar(file: File): Promise<AvatarHistoryItem> {
  const formData = new FormData()
  formData.append('file', file)
  const { data } = await http.post<ApiResponse<AvatarHistoryItem>>('/auth/profile/avatar', formData)
  return unwrapApiResponse(data, tr('ui.profile.avatar.upload.failed'), { requireData: true })
}

export async function selectProfileAvatar(avatarHistoryId: string): Promise<AvatarHistoryItem> {
  const { data } = await http.post<ApiResponse<AvatarHistoryItem>>(
    `/auth/profile/avatar/${encodeURIComponent(avatarHistoryId)}/select`,
  )
  return unwrapApiResponse(data, tr('ui.profile.could.not.change.avatar'), { requireData: true })
}

export async function changeOwnPassword(currentPassword: string, newPassword: string): Promise<void> {
  const { data } = await http.post<ApiResponse<unknown>>('/auth/changePassword', { currentPassword, newPassword })
  unwrapApiResponse(data, tr('ui.profile.password.failed'))
}
