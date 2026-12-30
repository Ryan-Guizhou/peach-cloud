import { computed, ref, shallowRef } from 'vue'
import { readLocale, saveLocale } from '../utils/locale-preference'

export interface Translations {
  defaultLocale: string
  locales: string[]
  languageNames?: Record<string, string>
  resources: Record<string, Record<string, string>>
}

const cacheKey = 'peach.frontend.translations'
let preferredLocale = readLocale()
export const locale = ref(preferredLocale ?? 'zh_CN')
const current = shallowRef<Translations>()
export const ready = computed(() => Boolean(current.value))
export const languages = computed(() => current.value?.locales ?? [])

export function languageName(code: string): string {
  const label = current.value?.languageNames?.[code]
  return typeof label === 'string' && label.trim() ? label.trim() : t('language.' + code, code)
}

function validBundle(value: unknown): value is Translations {
  if (!value || typeof value !== 'object') return false
  const bundle = value as Partial<Translations>
  if (!Array.isArray(bundle.locales)
    || !bundle.locales.includes('zh_CN') || new Set(bundle.locales).size !== bundle.locales.length
    || !bundle.locales.every(item => typeof item === 'string' && /^[a-z]{2,3}_[A-Z]{2}$/.test(item))
    || !bundle.defaultLocale || !bundle.locales.includes(bundle.defaultLocale)
    || !bundle.resources?.zh_CN || !Object.keys(bundle.resources.zh_CN).some(key => key.startsWith('ui.shell.'))) return false
  const enabled = bundle.locales
  return Object.entries(bundle.resources).every(([language, entries]) => enabled.includes(language)
    && entries && typeof entries === 'object' && !Array.isArray(entries)
    && Object.values(entries).every(text => typeof text === 'string'))
}

export function setLocale(value: unknown) {
  const next = String(value)
  if (!languages.value.includes(next)) return
  preferredLocale = next
  saveLocale(next)
  applyLocale(next)
}

function applyLocale(next: string) {
  const changed = locale.value !== next
  locale.value = next
  document.documentElement.lang = next.replace('_', '-')
  if (changed) window.dispatchEvent(new Event('peach:locale-changed'))
}

export function installBundle(bundle: unknown, persist = true) {
  if (!validBundle(bundle)) throw new Error('Invalid frontend translations')
  current.value = bundle
  applyLocale(preferredLocale && bundle.locales.includes(preferredLocale) ? preferredLocale : bundle.defaultLocale)
  if (persist) {
    try { localStorage.setItem(cacheKey, JSON.stringify(bundle)) }
    catch { /* 存储受限时仍使用本次成功加载的资源。 */ }
  }
}

try {
  const cached = localStorage.getItem(cacheKey)
  if (cached) installBundle(JSON.parse(cached), false)
} catch { /* 无有效缓存时等待首次加载。 */ }

function lookup(key: string): string | undefined {
  const bundle = current.value
  if (!bundle) return undefined
  for (const language of [locale.value, bundle.defaultLocale, 'zh_CN']) {
    const entries = bundle.resources[language]
    if (entries && Object.prototype.hasOwnProperty.call(entries, key) && entries[key]?.trim()) return entries[key]
  }
}

// 旧菜单由服务端返回中文名称，按基准语言映射到同一资源键。
const menuKeys = computed(() => new Map(Object.entries(current.value?.resources.zh_CN ?? {})
  .map(([key, text]) => [text, key] as const)))

export function t(key: string, fallback = key): string {
  return lookup(key) ?? lookup(menuKeys.value.get(key) ?? '') ?? fallback
}

export function tr(key: string, values: readonly unknown[] = []): string {
  const text = lookup(key) ?? '—'
  return values.length ? text.replace(/\{(\d+)\}/g, (_, index: string) => String(values[Number(index)] ?? '')) : text
}
