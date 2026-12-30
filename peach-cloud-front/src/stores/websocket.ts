import { tr } from '../composables/translations'
import { defineStore } from 'pinia'
import { notification } from 'ant-design-vue'

import { fetchUnreadCount } from '../api/message'
import { expireSession, readAuthSession } from '../utils/auth-storage'
import type { AuthSession } from '../types/auth'

interface WebSocketPayload {
  title?: string
  content?: string
  count?: number
  url?: string
  orgId?: string
  publicationId?: string
}

interface WebSocketEvent {
  type?: string
  payload?: WebSocketPayload
}

interface WebSocketState {
  connected: boolean
  unreadCount: number
  lastEventType: string
}

let activeSocket: WebSocket | null = null
let desiredSession: AuthSession | null = null
let retryTimer: ReturnType<typeof setTimeout> | undefined
let retryAttempt = 0
let unreadRequest = 0

function parseMessage(data: string): WebSocketEvent | null {
  try {
    const value: unknown = JSON.parse(data)
    if (typeof value !== 'object' || value === null) {
      return null
    }
    return value as WebSocketEvent
  } catch {
    return null
  }
}

function buildWebSocketUrl(session: AuthSession): string {
  const baseUrl = import.meta.env.VITE_WS_BASE_URL
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const host = window.location.host
  const endpoint = '/webSocket/message'
  const url = baseUrl ? String(baseUrl) : `${protocol}//${host}${endpoint}`
  const separator = url.includes('?') ? '&' : '?'
  return `${url}${separator}Authorization=${encodeURIComponent(session.token)}`
}

export const useWebSocketStore = defineStore('websocket', {
  state: (): WebSocketState => ({
    connected: false,
    unreadCount: 0,
    lastEventType: '',
  }),
  actions: {
    async refreshUnreadCount() {
      const current = ++unreadRequest
      const owner = readAuthSession()
      const count = await fetchUnreadCount()
      const active = readAuthSession()
      if (current === unreadRequest && owner && active && owner.userId === active.userId && owner.orgId === active.orgId) {
        this.unreadCount = count
      }
    },
    handleEvent(event: WebSocketEvent) {
      this.lastEventType = event.type ?? ''
      if (event.type === 'SETTINGS_CHANGED') {
        window.dispatchEvent(new Event('peach:settings-changed'))
        return
      }
      if (event.type?.startsWith('NOTICE_')) {
        if (!event.payload?.orgId || event.payload.orgId === readAuthSession()?.orgId) {
          window.dispatchEvent(new Event('peach:notice-changed'))
          void this.refreshUnreadCount().catch(() => { this.unreadCount = 0 })
        }
        return
      }
      if (event.type === 'CONNECTION_RECHECK') {
        activeSocket?.close()
        return
      }
      if (event.type === 'MESSAGE_CREATED') {
        notification.info({
          message: event.payload?.title ?? tr('ui.shell.new.message'),
          description: event.payload?.content ?? tr('ui.shell.open.the.message.center.for.details'),
        })
        void this.refreshUnreadCount()
        return
      }
      if (event.type === 'UNREAD_COUNT_CHANGED') {
        void this.refreshUnreadCount().catch(() => { this.unreadCount = 0 })
        return
      }
      if (event.type === 'KICK_OUT' || event.type === 'SESSION_EXPIRED') {
        const token = desiredSession?.token
        this.disconnect()
        expireSession(token, event.type === 'KICK_OUT')
        return
      }
      if (event.type === 'PERMISSION_CHANGED') {
        notification.warning({
          message: tr('ui.shell.permissions.updated'),
          description: tr('ui.shell.refresh.the.page.or.sign.in.again'),
        })
        return
      }
      if (event.type === 'SYSTEM_NOTICE') {
        notification.info({
          message: event.payload?.title ?? tr('ui.shell.system.notification'),
          description: event.payload?.content ?? tr('ui.shell.check.the.system.announcements'),
        })
      }
    },
    connect(session: AuthSession | null) {
      if (desiredSession?.token !== session?.token || desiredSession?.orgId !== session?.orgId) this.disconnect()
      desiredSession = session
      if (!session?.token || this.connected || activeSocket) {
        return
      }
      const socket = new WebSocket(buildWebSocketUrl(session))
      activeSocket = socket
      socket.onopen = () => {
        if (socket !== activeSocket) return
        retryAttempt = 0
        this.connected = true
        void this.refreshUnreadCount().catch(() => { this.unreadCount = 0 })
        window.dispatchEvent(new Event('peach:notice-changed'))
        window.dispatchEvent(new Event('peach:settings-changed'))
      }
      socket.onmessage = (event: MessageEvent<string>) => {
        if (socket !== activeSocket || session.token !== readAuthSession()?.token) return
        const parsed = parseMessage(event.data)
        if (parsed) {
          this.handleEvent(parsed)
        }
      }
      socket.onclose = () => {
        if (activeSocket !== socket) return
        this.connected = false
        activeSocket = null
        if (desiredSession) {
          // 踢出事件未送达时，通过受保护请求识别旧凭证，避免仅反复重连。
          if (session.token === readAuthSession()?.token) void this.refreshUnreadCount().catch(() => {})
          retryTimer = setTimeout(() => {
            retryTimer = undefined
            if (desiredSession) this.connect(readAuthSession())
          }, Math.min(30000, 1000 * 2 ** retryAttempt++))
        }
      }
      socket.onerror = () => {
        this.connected = false
      }
    },
    disconnect() {
      unreadRequest++
      desiredSession = null
      if (retryTimer) clearTimeout(retryTimer)
      retryTimer = undefined
      const previous = activeSocket
      activeSocket = null
      previous?.close()
      this.connected = false
      this.unreadCount = 0
      this.lastEventType = ''
    },
  },
})
