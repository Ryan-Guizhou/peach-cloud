const SESSION_KEY = 'peach.auth.session.v1'
const LOGIN_INFO_KEY = 'peach.auth.loginInfo.v1'

export interface ManualAccessResult {
  ok: boolean
  message?: string
  redirectUrl?: string
}

function isAuthEnabled(): boolean {
  return import.meta.env.VITE_MANUAL_AUTH_ENABLED !== 'false'
}

function readToken(): { token: string; storage: Storage } | null {
  for (const storage of [window.localStorage, window.sessionStorage]) {
    const raw = storage.getItem(SESSION_KEY)
    if (!raw) {
      continue
    }
    try {
      const parsed: unknown = JSON.parse(raw)
      if (typeof parsed !== 'object' || parsed === null) {
        continue
      }
      const record = parsed as { token?: unknown; expiresAt?: unknown }
      if (typeof record.token !== 'string' || record.token.length === 0) {
        continue
      }
      if (typeof record.expiresAt !== 'number' || record.expiresAt <= Date.now()) {
        continue
      }
      return { token: record.token, storage }
    } catch {
      continue
    }
  }
  return null
}

function buildLoginRedirect(): string {
  const loginPath = import.meta.env.VITE_MANUAL_LOGIN_PATH ?? '/login'
  const current = `${window.location.pathname}${window.location.search}${window.location.hash}`
  return `${loginPath}?redirect=${encodeURIComponent(current)}`
}

export async function verifyManualAccess(): Promise<ManualAccessResult> {
  if (!isAuthEnabled()) {
    return { ok: true }
  }

  const session = readToken()
  if (!session) {
    return {
      ok: false,
      message: '未登录，正在跳转登录页…',
      redirectUrl: buildLoginRedirect(),
    }
  }

  const apiBase = import.meta.env.VITE_MANUAL_API_BASE ?? '/api'
  try {
    const response = await fetch(`${apiBase}/auth/profile`, {
      headers: {
        Authorization: session.token,
      },
      credentials: 'include',
    })
    const body = response.ok ? await response.json() as { code?: unknown } | null : null
    const code = String(body?.code ?? '')
    if (response.status === 401 || code === '401') {
      const current = readToken()
      if (current && current.token !== session.token) return verifyManualAccess()
      if (current) {
        current.storage.removeItem(SESSION_KEY)
        current.storage.removeItem(LOGIN_INFO_KEY)
      }
      if (response.headers.get('x-peach-session-state') === 'replaced') {
        sessionStorage.setItem('peach.login.reason', 'ui.shell.your.account.signed.in.elsewhere.sign.in')
      }
      return {
        ok: false,
        message: '登录已失效，正在跳转登录页…',
        redirectUrl: buildLoginRedirect(),
      }
    }
    if (!response.ok || !/^2[0-9]{2}$/.test(code)) {
      return {
        ok: false,
        message: '登录校验失败，请稍后重试',
      }
    }
    return { ok: true }
  } catch {
    return {
      ok: false,
      message: '无法连接认证服务，请确认网关与 peach-auth 已启动',
    }
  }
}
