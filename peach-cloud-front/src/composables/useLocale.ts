import http, { unwrapApiResponse } from '../api/http'
import type { ApiResponse } from '../types/auth'
import { installBundle, languages, locale, setLocale, t, type Translations } from './translations'

let pending: Promise<void> | undefined
let refreshAgain = false

export function useLocale() {
  async function refresh() {
    refreshAgain = true
    if (pending) return pending
    pending = (async () => {
      do {
        refreshAgain = false
        const { data } = await http.get<ApiResponse<Translations>>('/setting/runtime/frontend')
        const bundle = unwrapApiResponse(data, 'Translation bundle unavailable', { requireData: true })
        if (!refreshAgain) installBundle(bundle)
      } while (refreshAgain)
    })().finally(() => { pending = undefined })
    return pending
  }
  return { locale, languages, t, setLocale, refresh }
}
