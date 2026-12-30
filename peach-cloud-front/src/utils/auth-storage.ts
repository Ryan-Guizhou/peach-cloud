import type { AuthSession, LoginInfo } from '../types/auth'

const SESSION_KEY = 'peach.auth.session.v1'
const LOGIN_INFO_KEY = 'peach.auth.loginInfo.v1'

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isRequiredString(value: unknown): value is string {
  return typeof value === 'string' && value.length > 0
}

function normalizeOptionalString(value: unknown): string | undefined {
  return typeof value === 'string' && value.length > 0 ? value : undefined
}

function normalizeRequiredString(value: unknown): string | null {
  if (typeof value === 'string' && value.length > 0) {
    return value
  }
  if (typeof value === 'number' && Number.isFinite(value)) {
    return String(value)
  }
  return null
}

function parsePermissionSnapshot(value: unknown): LoginInfo['permissionSnapshot'] {
  if (!isRecord(value)) {
    return undefined
  }
  return {
    roleList: Array.isArray(value.roleList) ? value.roleList as LoginInfo['roleList'] : [],
    menuList: Array.isArray(value.menuList) ? value.menuList as LoginInfo['menuList'] : [],
    routerList: Array.isArray(value.routerList) ? value.routerList as LoginInfo['routerList'] : [],
    resourceList: Array.isArray(value.resourceList) ? value.resourceList as NonNullable<LoginInfo['resourceList']> : [],
    permissionList: Array.isArray(value.permissionList)
      ? value.permissionList.filter((item): item is string => typeof item === 'string')
      : [],
    apiResourceCodes: Array.isArray(value.apiResourceCodes)
      ? value.apiResourceCodes.filter((item): item is string => typeof item === 'string')
      : undefined,
    buttonResourceCodes: Array.isArray(value.buttonResourceCodes)
      ? value.buttonResourceCodes.filter((item): item is string => typeof item === 'string')
      : undefined,
  }
}

function parseSession(raw: string | null): AuthSession | null {
  if (!raw) {
    return null
  }
  try {
    const value: unknown = JSON.parse(raw)
    if (!isRecord(value) || typeof value.expiresAt !== 'number') {
      return null
    }
    const token = normalizeRequiredString(value.token)
    const userId = normalizeRequiredString(value.userId)
    const userName = normalizeRequiredString(value.userName)
    const orgId = normalizeRequiredString(value.orgId)
    if (!token || !userId || !userName || !orgId) {
      return null
    }
    if (value.expiresAt <= Date.now()) {
      return null
    }
    return {
      token,
      userId,
      userName,
      orgId,
      orgName: normalizeOptionalString(value.orgName),
      expiresAt: value.expiresAt,
    }
  } catch {
    return null
  }
}

export function readAuthSession(): AuthSession | null {
  const localSession = parseSession(window.localStorage.getItem(SESSION_KEY))
  if (localSession) {
    return localSession
  }
  window.localStorage.removeItem(SESSION_KEY)
  window.localStorage.removeItem(LOGIN_INFO_KEY)
  const tabSession = parseSession(window.sessionStorage.getItem(SESSION_KEY))
  if (!tabSession) {
    window.sessionStorage.removeItem(SESSION_KEY)
    window.sessionStorage.removeItem(LOGIN_INFO_KEY)
  }
  return tabSession
}

export function readAuthLoginInfo(): LoginInfo | null {
  if (!readAuthSession()) {
    return null
  }
  const raw = window.localStorage.getItem(LOGIN_INFO_KEY) ?? window.sessionStorage.getItem(LOGIN_INFO_KEY)
  if (!raw) {
    return null
  }
  try {
    const value: unknown = JSON.parse(raw)
    if (!isRecord(value)
      || !isRequiredString(value.token)
      || !isRequiredString(value.userId)
      || !isRequiredString(value.userName)
      || !isRequiredString(value.orgId)) {
      return null
    }
    return {
      defaultRoute: normalizeOptionalString(value.defaultRoute),
      userId: value.userId,
      userName: value.userName,
      orgId: value.orgId,
      orgCode: normalizeOptionalString(value.orgCode),
      orgName: normalizeOptionalString(value.orgName),
      token: value.token,
      isDefaultPwd: typeof value.isDefaultPwd === 'number' ? value.isDefaultPwd : undefined,
      userOrgList: Array.isArray(value.userOrgList) ? value.userOrgList : [],
      roleList: Array.isArray(value.roleList) ? value.roleList : [],
      menuList: Array.isArray(value.menuList) ? value.menuList : [],
      routerList: Array.isArray(value.routerList) ? value.routerList : [],
      resourceList: Array.isArray(value.resourceList) ? value.resourceList : undefined,
      permissionList: Array.isArray(value.permissionList)
        ? value.permissionList.filter((item): item is string => typeof item === 'string' && item.length > 0)
        : undefined,
      permissionSnapshot: parsePermissionSnapshot(value.permissionSnapshot),
    }
  } catch {
    return null
  }
}

export function writeAuthSession(session: AuthSession, remember: boolean): void {
  clearAuthSession()
  const storage = remember ? window.localStorage : window.sessionStorage
  storage.setItem(SESSION_KEY, JSON.stringify(session))
}

export function writeAuthLoginInfo(loginInfo: LoginInfo, remember: boolean): void {
  const storage = remember ? window.localStorage : window.sessionStorage
  storage.setItem(LOGIN_INFO_KEY, JSON.stringify(loginInfo))
}

export function updateAuthLoginInfo(loginInfo: LoginInfo): void {
  const hasLocalInfo = window.localStorage.getItem(LOGIN_INFO_KEY) !== null
  const hasTabInfo = window.sessionStorage.getItem(LOGIN_INFO_KEY) !== null
  if (hasLocalInfo) {
    window.localStorage.setItem(LOGIN_INFO_KEY, JSON.stringify(loginInfo))
  }
  if (hasTabInfo || !hasLocalInfo) {
    window.sessionStorage.setItem(LOGIN_INFO_KEY, JSON.stringify(loginInfo))
  }
}

export function updateAuthSession(session: AuthSession): void {
  const hasLocalSession = window.localStorage.getItem(SESSION_KEY) !== null
  const hasTabSession = window.sessionStorage.getItem(SESSION_KEY) !== null
  if (hasLocalSession) {
    window.localStorage.setItem(SESSION_KEY, JSON.stringify(session))
  }
  if (hasTabSession || !hasLocalSession) {
    window.sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
  }
}

export function clearAuthSession(): void {
  window.localStorage.removeItem(SESSION_KEY)
  window.localStorage.removeItem(LOGIN_INFO_KEY)
  window.sessionStorage.removeItem(SESSION_KEY)
  window.sessionStorage.removeItem(LOGIN_INFO_KEY)
}

/** 只清理触发失效的会话，保留其后建立的新身份。整页导航同步释放旧路由、连接与页面状态。 */
export function expireSession(token: string | undefined, replaced: boolean) {
  if (!token || readAuthSession()?.token !== token) return
  clearAuthSession()
  // 通知同源手册重新校验自己的会话，不在标签页间传递凭证。
  try {
    if (typeof BroadcastChannel !== 'undefined') {
      const channel = new BroadcastChannel('peach.session.invalidated')
      channel.postMessage('recheck')
      channel.close()
    }
    sessionStorage.setItem('peach.login.reason', replaced
      ? 'ui.shell.your.account.signed.in.elsewhere.sign.in' : 'ui.login.expired')
  } finally {
    const current = window.location.pathname + window.location.search + window.location.hash
    const redirect = window.location.pathname === '/login' || replaced ? '' : '?redirect=' + encodeURIComponent(current)
    window.location.replace('/login' + redirect)
  }
}
