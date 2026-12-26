import { tr } from './translations'

export interface FieldRules {
  required?: boolean
  minLength?: number
  maxLength?: number
  format?: 'email' | 'integer'
}

export function fieldError(rules: FieldRules, value: unknown): string {
  const text = String(value ?? '')
  if (!text.trim()) return rules.required ? tr('common.required') : ''
  const min = rules.minLength ?? 0
  if (rules.maxLength !== undefined && (text.length < min || text.length > rules.maxLength)) {
    return tr('ui.form.length') + ' ' + min + '–' + rules.maxLength
  }
  if (rules.format === 'integer') {
    const n = Number(value)
    if (!Number.isInteger(n) || n < -2147483648 || n > 2147483647) return tr('ui.form.invalid')
  }
  if (rules.format === 'email') {
    const email = document.createElement('input')
    email.type = 'email'
    email.value = text
    if (!email.validity.valid) return tr('ui.form.invalid')
  }
  return ''
}
