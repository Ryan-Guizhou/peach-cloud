import { fetchCurrentProfile } from '../api/profile'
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

interface AuthState {
  avatarUrl?: string
  avatarLoaded: boolean
  avatarRequest: number
  session: AuthSession | null
  loginInfo: LoginInfo | null
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    avatarUrl: undefined,
    avatarLoaded: false,
    avatarRequest: 0,
    session: readAuthSession(),
    loginInfo: readAuthLoginInfo(),
  }),
  getters: {
    isAuthenticated: state => Boolean(state.session?.token && state.session.expiresAt > Date.now()),
    permissions: state => new Set(state.loginInfo?.permissionList ?? []),
  },
  actions: {
    setAvatar(url?: string) {
      this.avatarRequest++
      this.avatarUrl = url
      this.avatarLoaded = true
    },
    resetAvatar() {
      this.avatarRequest++
      this.avatarUrl = undefined
      this.avatarLoaded = false
    },
    async loadAvatar() {
      if (this.avatarLoaded || !this.session || !this.permissions.has('GET:/api/auth/profile')) return
      const current = ++this.avatarRequest
      try {
        const profile = await fetchCurrentProfile()
        if (current === this.avatarRequest && profile.userId === this.session?.userId) {
          this.setAvatar(profile.currentAvatar?.avatarUrl)
        }
      } catch {
        if (current === this.avatarRequest) this.resetAvatar()
      }
    },
    ensureValidSession() {
      const session = readAuthSession()
      if (!session || this.session?.token !== session.token || this.session?.orgId !== session.orgId) this.resetAvatar()
      if (!session) {
        this.session = null
        this.loginInfo = null
        clearAuthSession()
        return false
      }
      this.session = session
      const loginInfo = readAuthLoginInfo()
      this.loginInfo = loginInfo?.token === session.token && loginInfo.orgId === session.orgId ? loginInfo : null
      return true
    },
    establishSession(loginInfo: LoginInfo, remember: boolean) {
      this.resetAvatar()
      const session: AuthSession = {
        token: loginInfo.token,
        userId: loginInfo.userId,
        userName: loginInfo.userName,
        orgId: loginInfo.orgId,
        orgName: loginInfo.orgName,
        expiresAt: Date.now() + (remember ? REMEMBER_DURATION : TAB_DURATION),
      }
      try {
        writeAuthSession(session, remember)
        writeAuthLoginInfo(loginInfo, remember)
      } catch (error) {
        this.clearSession()
        throw error
      }
      this.session = session
      this.loginInfo = loginInfo
    },
    replaceLoginInfo(loginInfo: LoginInfo) {
      const expiresAt = this.session?.expiresAt ?? Date.now() + TAB_DURATION
      this.resetAvatar()
      const session: AuthSession = {
        token: loginInfo.token,
        userId: loginInfo.userId,
        userName: loginInfo.userName,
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
      this.resetAvatar()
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
