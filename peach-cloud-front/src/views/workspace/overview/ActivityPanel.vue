<script setup lang="ts">
import {
  Alert as AAlert,
  Button as AButton,
  RadioButton as ARadioButton,
  RadioGroup as ARadioGroup,
  Skeleton as ASkeleton,
  Space as ASpace,
} from 'ant-design-vue'
import { locale, tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { fetchDashboard } from '../../../api/dashboard'
import ActivityTrend from './ActivityTrend.vue'
import type { Dashboard, DashboardScope } from '../../../api/dashboard'
import { usePermission } from '../../../composables/usePermission'
import { useAuthStore } from '../../../stores/auth'

const auth = useAuthStore()
const { hasPermission } = usePermission()
const canGlobal = computed(() => hasPermission('GET:/api/auth/dashboard/global'))
const canOrg = computed(() => hasPermission('GET:/api/auth/dashboard/organization'))
const chosen = ref<DashboardScope>('global')
const scope = computed(() => canGlobal.value && (!canOrg.value || chosen.value === 'global') ? 'global' : 'organization')
const period = ref<7 | 30>(7)
const updated = ref('')
const summary = ref<Dashboard>()
const busy = ref(false)
const failure = ref('')
const peopleLabel = computed(() => scope.value === 'global' ? tr('ui.workspace.system.users') : tr('ui.workspace.organization.members'))
const comparable = computed(() => {
  const first = summary.value?.firstDay
  const start = summary.value?.days[0]?.day
  if (!first || !start) return false
  return Date.parse(start) - Date.parse(first) >= period.value * 86400000
})
let request: AbortController | undefined

function change(value: number, previous: number) {
  const delta = value - previous
  if (!delta) return tr('ui.workspace.unchanged')
  return tr('ui.workspace.compared.with.previous.period') + (delta > 0 ? '+' : '') + delta.toLocaleString()
}

const cards = computed(() => {
  const data = summary.value
  if (!data) return []
  return [
    { label: peopleLabel.value, value: data.users, note: tr('ui.workspace.total.users'), color: 'var(--color-accent)',
      icon: 'M15 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M3 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2 M18 4a4 4 0 0 1 0 7' },
    { label: tr('ui.workspace.new.users'), value: data.newUsers, note: change(data.newUsers, data.previousNewUsers), color: 'var(--series-three)',
      icon: 'M3 17l6-6 4 4 8-10 M14 5h7v7' },
    { label: tr('ui.workspace.page.views'), value: data.firstDay ? data.views : undefined, color: 'var(--color-accent)',
      note: comparable.value ? change(data.views, data.previousViews) : tr('ui.workspace.insufficient.previous.data'),
      icon: 'M2 12Q12-3 22 12Q12 27 2 12Z M15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0' },
    { label: tr('ui.workspace.unique.visitors'), value: data.firstDay ? data.visitors : undefined, color: 'var(--series-two)', note: tr('ui.workspace.unique.accounts'),
      icon: 'M14 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M2 20a8 7 0 0 1 11-6 M14 18l3 3 5-7' },
  ]
})

async function refresh() {
  request?.abort()
  updated.value = ''
  summary.value = undefined
  failure.value = ''
  busy.value = false
  if (!canGlobal.value && !canOrg.value) return
  const current = new AbortController()
  request = current
  busy.value = true
  try {
    const data = await fetchDashboard(scope.value, period.value, current.signal)
    if (current.signal.aborted) return
    summary.value = data
    updated.value = new Date().toLocaleTimeString(locale.value.replace('_', '-'), { hour12: false })
  } catch (error: unknown) {
    if (!current.signal.aborted) failure.value = error instanceof Error ? error.message : tr('ui.dashboard.dashboard.unavailable')
  } finally {
    if (!current.signal.aborted) busy.value = false
  }
}

watch([() => auth.session?.orgId, () => auth.session?.userId, scope, period, canGlobal, canOrg], refresh, { immediate: true })
onBeforeUnmount(() => request?.abort())
</script>

<template>
  <section v-if="canGlobal || canOrg" class="activity" :aria-label="tr('ui.workspace.dashboard')">
    <header>
      <div class="title">
        <h2>{{ scope === 'global' ? tr('ui.workspace.all.organizations') : auth.session?.orgName }} {{ tr('ui.workspace.overview') }}</h2>
        <span v-if="updated">{{ tr('ui.workspace.updated') }} {{ updated }}</span>
      </div>
      <a-space wrap>
        <a-radio-group v-if="canGlobal && canOrg" v-model:value="chosen" size="small" :aria-label="tr('ui.workspace.scope')">
          <a-radio-button value="global">{{ tr('ui.workspace.all.organizations') }}</a-radio-button>
          <a-radio-button value="organization">{{ tr('ui.workspace.this.organization') }}</a-radio-button>
        </a-radio-group>
        <a-radio-group v-model:value="period" size="small" :aria-label="tr('ui.workspace.period')">
          <a-radio-button :value="7">{{ tr('ui.workspace.last.7.days') }}</a-radio-button>
          <a-radio-button :value="30">{{ tr('ui.workspace.last.30.days') }}</a-radio-button>
        </a-radio-group>
        <a-button size="small" :loading="busy" :disabled="busy" @click="refresh">{{ tr('ui.shell.refresh') }}</a-button>
      </a-space>
    </header>
    <a-alert v-if="failure" type="warning" show-icon :message="failure" />
    <a-skeleton v-else-if="busy" active />
    <template v-else-if="summary">
      <div class="metrics">
        <article v-for="card in cards" :key="card.label" :style="{ '--tone': card.color }">
          <span>{{ card.label }}</span>
          <svg aria-hidden="true" viewBox="0 0 24 24"><path :d="card.icon" /></svg>
          <strong>{{ card.value?.toLocaleString() ?? '—' }}</strong>
          <small>{{ card.note }}</small>
        </article>
      </div>
      <ActivityTrend :days="summary.days" />
      <div class="notes">
        <span>{{ scope === 'global' ? tr('ui.workspace.new.users.by.account.creation.date') : tr('ui.workspace.new.users.by.organization.join.date') }} {{ tr('ui.workspace.views.cover.authorized.signed.in.users.only') }}</span>
        <span v-if="summary.firstDay">{{ tr('ui.workspace.first.collected') }} {{ summary.firstDay }}</span>
      </div>
    </template>
  </section>
</template>

<style scoped>
.activity { display: grid; gap: 16px; margin: 24px 0; grid-template-columns: minmax(0, 1fr); }
header, .title, .notes { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
header, .notes { justify-content: space-between; }
h2 { margin: 0; font-size: 18px; font-weight: 650; }
.title span, .notes, small { font-size: 12px; color: var(--color-text-secondary); }
.metrics { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; }
article { position: relative; border-radius: var(--card-radius); border: 1px solid var(--color-border); padding: 20px; background: white; box-shadow: var(--shadow-raised); }
article span { display: block; padding-right: 36px; overflow-wrap: anywhere; color: var(--color-text-secondary); font-size: 14px; font-weight: 550; }
article svg { position: absolute; right: 16px; top: 15px; width: 34px; height: 34px; padding: 7px; background: color-mix(in srgb, var(--tone) 9%, white); border-radius: 10px; fill: none; stroke: var(--tone); stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
strong { display: block; margin: 12px 0 4px; font-size: clamp(24px, 2vw, 32px); font-weight: 700; font-variant-numeric: tabular-nums; overflow-wrap: anywhere; }
@media (max-width: 1120px) { .metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 540px) {
  article { padding: 14px; }
  .metrics { gap: 10px; }
  article svg { width: 24px; height: 24px; right: 8px; top: 12px; padding: 4px; }
  article span { font-size: 13px; }
}
</style>
