import { locale, tr } from '../composables/translations'
import axios from 'axios'

import { clearAuthSession, readAuthSession } from '../utils/auth-storage'
import type { ApiResponse } from '../types/auth'

const LOGIN_PATH = '/login'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  timeout: 12000,
  withCredentials: true,
})

http.interceptors.request.use((config) => {
  config.headers.set('Accept-Language', locale.value.replace('_', '-'))
  const session = readAuthSession()
  if (session?.token) {
    config.headers.set('Authorization', session.token)
  }
  return config
})

http.interceptors.response.use(
  response => response,
  (error: unknown) => {
    if (axios.isAxiosError(error)) {
      if (error.response?.status === 401) {
        clearAuthSession()
        const currentPath = `${window.location.pathname}${window.location.search}${window.location.hash}`
        const redirect = currentPath && currentPath !== LOGIN_PATH
          ? `?redirect=${encodeURIComponent(currentPath)}`
          : ''
        window.location.replace(`${LOGIN_PATH}${redirect}`)
      }
      const status = error.response?.status
      const url = error.config?.url
      let message = tr('ui.http.network.request.failed')
      const payload: unknown = error.response?.data
      const serverMessage = typeof payload === 'object' && payload !== null && 'msg' in payload
        && typeof payload.msg === 'string' ? payload.msg : undefined
      if (serverMessage) {
        message = serverMessage
      } else if (error.code === 'ECONNABORTED' || error.message.includes('timeout')) {
        message = tr('ui.http.request.timed.out.check.the.service.0', [url || ''])
      } else if (error.code === 'ERR_NETWORK' || !error.response) {
        message = tr('ui.http.cannot.reach.the.server.check.the.gateway', [url || ''])
      } else if (status) {
        message = tr('ui.http.status', [status])
      }
      const wrappedError = new Error(message)
      ;(wrappedError as Error & { cause?: unknown }).cause = error
      return Promise.reject(wrappedError)
    }
    return Promise.reject(error)
  },
)

export default http

export function isSuccessCode(code: unknown): boolean {
  if (typeof code === 'number') {
    return code >= 200 && code < 300
  }
  if (typeof code === 'string') {
    return /^2\d{2}$/.test(code)
  }
  return false
}

export function unwrapApiResponse<T>(
  response: ApiResponse<T> | undefined | null,
  fallbackMessage = tr('ui.http.request.failed'),
  options: { requireData?: boolean } = {},
): T {
  if (!response) {
    throw new Error(tr('ui.http.empty.response'))
  }
  if (!isSuccessCode(response.code)) {
    throw new Error(response.msg || fallbackMessage)
  }
  if (options.requireData && (response.data === undefined || response.data === null)) {
    throw new Error(response.msg || tr('ui.http.no.valid.data.returned'))
  }
  return response.data as T
}
