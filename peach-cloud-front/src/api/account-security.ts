import http, { unwrapApiResponse } from './http'
import { getCaptchaClientContext } from '../utils/captcha-client'
import type { ApiResponse } from '../types/auth'

export interface IdentityChallenge {
  challengeId: string
  expiresInSeconds: number
}

export interface SecurityStatus {
  emailVerified: boolean
  mobileVerified: boolean
  emailLoginEnabled: boolean
  mobileLoginEnabled: boolean
}

export async function requestIdentityChallenge(mode: 'ACTIVATE' | 'RECOVER' | 'CONTACT', request: {
  username?: string
  loginType?: 'USER_CODE' | 'EMAIL' | 'MOBILE_PHONE'
  contact?: string
  password?: string
  enableLogin?: boolean
  captchaVerification?: string
}): Promise<IdentityChallenge> {
  const path = mode === 'ACTIVATE' ? 'activation' : mode === 'RECOVER' ? 'recovery' : 'contact'
  const { data } = await http.post<ApiResponse<IdentityChallenge>>(`/auth/security/${path}/start`, {
    ...request,
    clientUid: getCaptchaClientContext().clientUid,
  })
  return unwrapApiResponse(data, '无法发送验证请求，请稍后重试', { requireData: true })
}

export async function verifyIdentityChallenge(mode: 'ACTIVATE' | 'RECOVER' | 'CONTACT', request: {
  challengeId: string
  code: string
  newPassword?: string
}): Promise<void> {
  const path = mode === 'ACTIVATE' ? 'activate' : mode === 'RECOVER' ? 'reset' : 'contact/verify'
  const { data } = await http.post<ApiResponse<unknown>>(`/auth/security/${path}`, request)
  unwrapApiResponse(data, '验证失败或已过期，请重新发送')
}

export async function fetchSecurityStatus(): Promise<SecurityStatus> {
  const { data } = await http.get<ApiResponse<SecurityStatus>>('/auth/security/status')
  return unwrapApiResponse(data, '加载安全设置失败', { requireData: true })
}
