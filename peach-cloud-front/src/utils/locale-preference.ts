const KEY = 'peach.locale'
export function readLocale(): string | undefined {
  try {
    const value = localStorage.getItem(KEY)
    return value && /^[a-z]{2,3}_[A-Z]{2}$/.test(value) ? value : undefined
  } catch { return undefined }
}
export function saveLocale(locale: string) {
  try { localStorage.setItem(KEY, locale) } catch { /* 受限存储下保留本次页面语言。 */ }
}
