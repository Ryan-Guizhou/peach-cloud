import http, { unwrapApiResponse } from '../api/http'
import type { ApiResponse } from '../types/auth'
import { installBundle, languages, locale, revision, setLocale, t, type Translations } from './translations'

let pending: Promise<void> | undefined
let refreshAgain = false
let versionCheck: Promise<void> | undefined

export function useLocale() {
  async function refresh() {
    refreshAgain = true
    if (pending) return pending
    pending = (async () => {
      do {
        refreshAgain = false
        const { data } = await http.get<ApiResponse<Translations>>('/setting/runtime/frontend')
        const bundle = unwrapApiResponse(data, 'Translation bundle unavailable', { requireData: true })
        installBundle(bundle)
      } while (refreshAgain)
    })().finally(() => { pending = undefined })
    return pending
  }
  async function checkVersion() {
    if (pending) return pending
    if (versionCheck) return versionCheck
    versionCheck = (async () => {
      const { data } = await http.get<ApiResponse<number>>('/setting/runtime/version')
      const current = unwrapApiResponse(data, 'Translation revision unavailable', { requireData: true })
      if (current !== revision.value) await refresh()
    })().finally(() => { versionCheck = undefined })
    return versionCheck
  }
  return { locale, revision, languages, t, setLocale, refresh, checkVersion }
}
