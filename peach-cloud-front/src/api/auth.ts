import { tr } from '../composables/translations'
import http from './http'
import { unwrapApiResponse } from './http'
import { getCaptchaClientContext } from '../utils/captcha-client'
import type {
  ApiResponse,
  CaptchaChallenge,
  CaptchaCheckResult,
  CaptchaRequestPayload,
  LoginInfo,
  LoginInitInfo,
  LoginRequest,
} from '../types/auth'

function withCaptchaClient(payload: Partial<CaptchaRequestPayload>): CaptchaRequestPayload {
  const client = getCaptchaClientContext()
  return {
    captchaType: payload.captchaType ?? 'BLOCKPUZZLE',
    clientUid: payload.clientUid ?? client.clientUid,
    browserInfo: payload.browserInfo ?? client.browserInfo,
    token: payload.token,
    answer: payload.answer,
  }
}

export function normalizeLoginInfo(info: LoginInfo): LoginInfo {
  return {
    ...info,
    userOrgList: info.userOrgList ?? [],
    roleList: info.roleList ?? [],
    menuList: info.menuList ?? [],
    routerList: info.routerList ?? [],
    resourceList: info.resourceList ?? [],
    permissionList: info.permissionList ?? [],
  }
}

export async function initLogin(): Promise<LoginInitInfo> {
  const { data } = await http.post<ApiResponse<LoginInitInfo>>('/auth/init')
  return unwrapApiResponse(data, tr('ui.shell.sign.in.initialization.failed'), { requireData: true })
}

export async function fetchLoginCaptcha(captchaType: string): Promise<CaptchaChallenge> {
  const { data } = await http.post<ApiResponse<CaptchaChallenge>>('/auth/getCaptcha', withCaptchaClient({ captchaType }))
  return unwrapApiResponse(data, tr('ui.shell.unable.to.load.verification.code'), { requireData: true })
}

export async function verifyLoginCaptcha(request: {
  captchaType: string
  token: string
  answer: string
}): Promise<CaptchaCheckResult> {
  const { data } = await http.post<ApiResponse<CaptchaCheckResult>>('/auth/checkCaptcha', withCaptchaClient(request))
  return unwrapApiResponse(data, tr('ui.shell.verification.failed'), { requireData: true })
}

export async function submitLogin(request: LoginRequest): Promise<LoginInfo> {
  const client = getCaptchaClientContext()
  const { data } = await http.post<ApiResponse<LoginInfo>>('/auth/login', {
    ...request,
    clientUid: request.clientUid ?? client.clientUid,
  })
  return normalizeLoginInfo(unwrapApiResponse(data, tr('ui.shell.sign.in.failed'), { requireData: true }))
}

export async function submitLogout(): Promise<void> {
  const { data } = await http.post<ApiResponse<unknown>>('/auth/logout')
  unwrapApiResponse(data, tr('ui.shell.sign.out.failed'))
}

export interface LoginPolicy {
  enabled: boolean
  type: 'BLOCKPUZZLE' | 'CLICKWORD'
}

export async function fetchLoginPolicy(): Promise<LoginPolicy> {
  const { data } = await http.get<ApiResponse<LoginPolicy>>('/setting/quickCode/loginPolicy')
  return unwrapApiResponse(data, tr('ui.http.request.failed'), { requireData: true })
}

export async function saveLoginPolicy(policy: LoginPolicy) {
  const { data } = await http.post<ApiResponse<void>>('/setting/quickCode/loginPolicy', policy)
  unwrapApiResponse(data)
}

export async function previewCaptcha(type: LoginPolicy['type']) {
  const { data } = await http.post<ApiResponse<CaptchaChallenge>>('/auth/previewCaptcha', withCaptchaClient({ captchaType: type }))
  return unwrapApiResponse(data, tr('ui.shell.verification.challenge.unavailable'), { requireData: true })
}
