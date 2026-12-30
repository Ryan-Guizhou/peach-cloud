import { readAuthSession } from './auth-storage'

function resolveManualBaseUrl(): string {
  const base = import.meta.env.VITE_MANUAL_BASE_URL
  if (typeof base === 'string' && base.length > 0) {
    return base.endsWith('/') ? base : `${base}/`
  }
  return '/manual/'
}

export function manualRedirect(value: unknown): string | undefined {
  if (typeof value !== 'string' || !/^\/(?![\\/])/.test(value)) return
  const base = new URL(resolveManualBaseUrl(), window.location.origin)
  const target = new URL(value, window.location.origin)
  if (base.origin !== window.location.origin || target.origin !== base.origin
    || base.pathname === '/' || !target.pathname.startsWith(base.pathname)) return
  return target.href
}

export function isManualFeatureEnabled(): boolean {
  return import.meta.env.VITE_MANUAL_ENABLED !== 'false'
}

export function openPeachManual(path = '/'): void {
  const base = new URL(resolveManualBaseUrl(), window.location.origin)
  const target = new URL(path.replace(/^\/+/, ''), base)
  if (!readAuthSession()) {
    const local = target.origin === window.location.origin ? target.pathname + target.search + target.hash : ''
    window.location.assign(local ? '/login?redirect=' + encodeURIComponent(local) : '/login')
    return
  }

  if (target.origin !== window.location.origin) {
    window.open(target.href, '_blank', 'noopener,noreferrer')
    return
  }
  // 同源空白页继承当前标签的 sessionStorage，导航前断开 opener，避免持久化登录凭证。
  const tab = window.open('about:blank', '_blank')
  if (!tab) {
    window.location.assign(target.href)
    return
  }
  tab.opener = null
  tab.location.replace(target.href)
}
