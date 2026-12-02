import { defineStore } from 'pinia'

import type { AuthSession, LoginInfo } from '../types/auth'
import {
  clearAuthSession,
  readAuthLoginInfo,
  readAuthSession,
  updateAuthLoginInfo,
  updateAuthSession,
  writeAuthLoginInfo,
  writeAuthSession,
} from '../utils/auth-storage'

const REMEMBER_DURATION = 7 * 24 * 60 * 60 * 1000
const TAB_DURATION = 12 * 60 * 60 * 1000

// 平台会话的租户机构在服务端为null；本地空字符串仅用于兼容现有展示字段。
function normalizeScope(info: LoginInfo): LoginInfo {
  return info.authDomain === 'PLATFORM'
    ? { ...info, tenantId: '', orgId: '' }
    : { ...info, authDomain: 'TENANT', memberId: undefined }
}

interface AuthState {
  session: AuthSession | null
  loginInfo: LoginInfo | null
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    session: readAuthSession(),
    loginInfo: readAuthLoginInfo(),
  }),
  getters: {
    isAuthenticated: state => Boolean(state.session?.token && state.session.expiresAt > Date.now()),
    permissions: state => new Set(state.loginInfo?.permissionList ?? []),
  },
  actions: {
    ensureValidSession() {
      const session = readAuthSession()
      const loginInfo = readAuthLoginInfo()
      if (!session || !loginInfo || loginInfo.token !== session.token) {
        this.session = null
        this.loginInfo = null
        clearAuthSession()
        return false
      }
      this.session = session
      this.loginInfo = loginInfo
      return true
    },
    establishSession(info: LoginInfo, remember: boolean) {
      const loginInfo = normalizeScope(info)
      const session: AuthSession = {
        token: loginInfo.token,
        authDomain: loginInfo.authDomain,
        memberId: loginInfo.memberId,
        userId: loginInfo.userId,
        userName: loginInfo.userName,
        tenantId: loginInfo.tenantId,
        tenantName: loginInfo.tenantName,
        orgId: loginInfo.orgId,
        orgName: loginInfo.orgName,
        expiresAt: Date.now() + (remember ? REMEMBER_DURATION : TAB_DURATION),
      }
      this.session = session
      this.loginInfo = loginInfo
      writeAuthSession(session, remember)
      writeAuthLoginInfo(loginInfo, remember)
    },
    replaceLoginInfo(info: LoginInfo) {
      const loginInfo = normalizeScope(info)
      const expiresAt = this.session?.expiresAt ?? Date.now() + TAB_DURATION
      const session: AuthSession = {
        token: loginInfo.token,
        authDomain: loginInfo.authDomain,
        memberId: loginInfo.memberId,
        userId: loginInfo.userId,
        userName: loginInfo.userName,
        tenantId: loginInfo.tenantId,
        tenantName: loginInfo.tenantName,
        orgId: loginInfo.orgId,
        orgName: loginInfo.orgName,
        expiresAt,
      }
      this.session = session
      this.loginInfo = loginInfo
      updateAuthSession(session)
      updateAuthLoginInfo(loginInfo)
    },
    clearSession() {
      this.session = null
      this.loginInfo = null
      clearAuthSession()
    },
    updateProfileName(userName: string) {
      if (this.session) {
        this.session = {
          ...this.session,
          userName,
        }
        updateAuthSession(this.session)
      }
      if (this.loginInfo) {
        this.loginInfo = {
          ...this.loginInfo,
          userName,
        }
        updateAuthLoginInfo(this.loginInfo)
      }
    },
  },
})
