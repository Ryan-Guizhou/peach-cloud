import { tr } from './translations'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { settingPost } from '../api/setting'
import type { SettingPage, SettingOption } from '../api/setting'
import { useLocale } from './useLocale'
import { useAuthStore } from '../stores/auth'

interface ValueOption extends SettingOption { messageKey?: string }
export function useValueSet(code: string, enabled = true) {
  const { t, locale } = useLocale()
  const auth = useAuthStore()
  const rows = ref<ValueOption[]>([])
  const total = ref(0)
  const loading = ref(false)
  const error = ref('')
  const keyword = ref('')
  const pageNum = ref(1)
  let request: AbortController | undefined
  let disposed = false
  const options = computed(() => rows.value.map(row => ({ value: row.value,
    label: row.messageKey ? t(row.messageKey, row.label) : row.label })))
  async function load() {
    if (!enabled) return
    request?.abort()
    const current = new AbortController()
    request = current
    loading.value = true
    try {
      const result = await settingPost<SettingPage<ValueOption>>('/setting/valueSet/resolve',
        { valueSetCode: code, keyword: keyword.value, pageNum: pageNum.value, pageSize: 100 }, current.signal)
      if (!Array.isArray(result?.result)) throw new Error(tr('ui.shell.could.not.load.options'))
      if (!disposed && request === current) { rows.value = result.result; total.value = result.total; error.value = '' }
    } catch (value: unknown) {
      if (!disposed && !current.signal.aborted && request === current) {
        error.value = value instanceof Error ? value.message : tr('ui.shell.could.not.load.options')
      }
    } finally { if (!disposed && request === current) loading.value = false }
  }
  watch(() => auth.session?.orgId, () => { rows.value = []; pageNum.value = 1; void load() })
  watch([keyword, locale], () => { pageNum.value = 1; void load() })
  onMounted(() => { void load(); window.addEventListener('peach:settings-changed', load) })
  onBeforeUnmount(() => { disposed = true; request?.abort(); window.removeEventListener('peach:settings-changed', load) })
  return { options, total, loading, error, keyword, pageNum, load }
}
