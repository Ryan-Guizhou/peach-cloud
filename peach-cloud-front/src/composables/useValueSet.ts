import { tr } from './translations'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { settingPost } from '../api/setting'
import type { SettingPage, SettingOption } from '../api/setting'
import type { AuthSession } from '../types/auth'
import { useLocale } from './useLocale'
import { useAuthStore } from '../stores/auth'

interface ValueOption extends SettingOption { messageKey?: string }
interface PendingOptions {
  controller: AbortController
  response: Promise<SettingPage<ValueOption>>
  readers: number
}

// 仅共享同一会话中的在途请求。动态值集可能含用户信息，完成后不保留结果。
let requests = new WeakMap<AuthSession, Map<string, PendingOptions>>()
function invalidateOptions() {
  requests = new WeakMap<AuthSession, Map<string, PendingOptions>>()
}
window.addEventListener('peach:settings-changed', invalidateOptions)
if (import.meta.hot) import.meta.hot.dispose(() => window.removeEventListener('peach:settings-changed', invalidateOptions))

function requestOptions(session: AuthSession, code: string, keyword: string, pageNum: number) {
  const pending = requests.get(session) ?? new Map<string, PendingOptions>()
  requests.set(session, pending)
  const key = JSON.stringify([session.userId, session.orgId, code, keyword, pageNum])
  let entry = pending.get(key)
  if (!entry) {
    const controller = new AbortController()
    const response = settingPost<SettingPage<ValueOption>>('/setting/valueSet/resolve',
      { valueSetCode: code, keyword, pageNum, pageSize: 100 }, controller.signal)
      .finally(() => {
        if (pending.get(key)?.controller === controller) pending.delete(key)
      })
    entry = { controller, response, readers: 0 }
    pending.set(key, entry)
  }
  const shared = entry
  shared.readers++
  return {
    response: shared.response,
    release() {
      if (--shared.readers === 0 && pending.get(key) === shared) {
        pending.delete(key)
        shared.controller.abort()
      }
    },
  }
}

export function useValueSet(code: string, enabled = true) {
  const { t } = useLocale()
  const auth = useAuthStore()
  const rows = ref<ValueOption[]>([])
  const total = ref(0)
  const loading = ref(false)
  const error = ref('')
  const keyword = ref('')
  const pageNum = ref(1)
  let request: ReturnType<typeof requestOptions> | undefined
  const options = computed(() => rows.value.map(row => ({ value: row.value,
    label: row.messageKey ? t(row.messageKey, row.label) : row.label })))
  async function load() {
    if (!enabled) return
    request?.release()
    request = undefined
    if (!auth.session) {
      loading.value = false
      return
    }
    const current = requestOptions(auth.session, code, keyword.value, pageNum.value)
    request = current
    loading.value = true
    try {
      const result = await current.response
      if (request !== current) return
      const items = result?.result ?? (result?.total === 0 ? [] : undefined)
      if (!Array.isArray(items)) throw new Error(tr('ui.shell.could.not.load.options'))
      rows.value = items
      total.value = result.total
      error.value = ''
    } catch (value: unknown) {
      if (request === current) {
        error.value = value instanceof Error ? value.message : tr('ui.shell.could.not.load.options')
      }
    } finally {
      if (request === current) {
        current.release()
        request = undefined
        loading.value = false
      }
    }
  }
  watch([() => auth.session?.token, () => auth.session?.orgId, () => auth.session?.userId], () => {
    rows.value = []
    total.value = 0
    error.value = ''
    pageNum.value = 1
    void load()
  })
  watch(keyword, () => { pageNum.value = 1; void load() })
  onMounted(() => {
    window.addEventListener('peach:settings-changed', load)
    void load()
  })
  onBeforeUnmount(() => {
    window.removeEventListener('peach:settings-changed', load)
    request?.release()
    request = undefined
  })
  return { options, total, loading, error, keyword, pageNum, load }
}
