<script setup lang="ts">
import { Empty as AEmpty, RadioButton as ARadioButton, RadioGroup as ARadioGroup } from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, ref, watch } from 'vue'
import type { DashboardDay } from '../../../api/dashboard'

const props = defineProps<{ days: DashboardDay[] }>()
const metrics = computed(() => ({ views: tr('ui.workspace.views'), visitors: tr('ui.workspace.unique.visitors'), newUsers: tr('ui.workspace.new.users') }))
type Metric = keyof typeof metrics.value
const metric = ref<Metric>('views')
const selected = ref(props.days.length - 1)
const detail = computed(() => props.days[selected.value])
const step = computed(() => Math.max(1, Math.ceil(Math.max(...props.days.map(day => day[metric.value] ?? 0)) / 4)))
const points = computed(() => props.days.flatMap((day, index) => {
  const value = day[metric.value]
  if (value == null) return []
  return [{ x: (index + 0.5) * 100 / props.days.length, y: 100 - value * 25 / step.value, value, index }]
}))
const line = computed(() => points.value.map(point => point.x + ',' + point.y).join(' '))
const area = computed(() => {
  const rows = points.value
  return rows.length ? rows[0].x + ',100 ' + line.value + ' ' + rows[rows.length - 1].x + ',100' : ''
})
const peak = computed(() => points.value.reduce((max, point) => Math.max(max, point.value), 0))
const labels = computed(() => props.days.map((day, index) =>
  props.days.length <= 7 || index % 6 === 0 || index === props.days.length - 1 ? day.day.slice(5) : ''))
watch(() => props.days, days => { selected.value = days.length - 1 })

function move(index: number, event: KeyboardEvent) {
  const target = event.currentTarget
  if (!(target instanceof HTMLElement)) return
  const next = target.parentElement?.children[index]
  if (next instanceof HTMLElement) next.focus()
}
</script>

<template>
  <div class="trend">
    <figure>
      <figcaption>
        <h3>{{ tr('ui.workspace.daily.trend') }}</h3>
        <a-radio-group v-model:value="metric" size="small" :aria-label="tr('ui.workspace.metric')">
          <a-radio-button v-for="(label, key) in metrics" :key="key" :value="key">{{ label }}</a-radio-button>
        </a-radio-group>
      </figcaption>
      <div v-if="points.length" class="plot" :class="metric">
        <div v-for="n in 5" :key="n" class="guide" :style="{ top: (n - 1) * 25 + '%' }">
          <span>{{ ((5 - n) * step).toLocaleString() }}</span>
        </div>
        <svg aria-hidden="true" viewBox="0 0 100 100" preserveAspectRatio="none">
          <defs>
            <linearGradient id="workspace-fill" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="currentColor" stop-opacity=".22" />
              <stop offset="100%" stop-color="currentColor" stop-opacity=".02" />
            </linearGradient>
          </defs>
          <polygon :points="area" fill="url(#workspace-fill)" />
          <polyline :points="line" fill="none" stroke="currentColor" stroke-width="2.5"
            vector-effect="non-scaling-stroke" stroke-linejoin="round" />
        </svg>
        <div class="targets">
          <button v-for="(day, index) in days" :key="day.day" type="button"
            :aria-label="day.day + ' ' + metrics[metric] + ' ' + (day[metric] ?? tr('ui.workspace.not.collected'))"
            :aria-pressed="index === selected" :tabindex="index === selected ? 0 : -1"
            @mouseenter="selected = index" @focus="selected = index" @click="selected = index"
            @keydown.left.prevent="move(index - 1, $event)" @keydown.right.prevent="move(index + 1, $event)">
            <span>{{ labels[index] }}</span>
          </button>
        </div>
        <i v-for="point in points" :key="point.index" :class="{ picked: point.index === selected }"
          :style="{ left: point.x + '%', top: point.y + '%' }" />
      </div>
      <a-empty v-else :description="tr('ui.workspace.no.page.views.yet')" />
      <div v-if="points.length" class="caption">
        <span>{{ tr('ui.workspace.peak.day.this.period') }} <strong>{{ peak.toLocaleString() }}</strong></span>
        <span>{{ tr('ui.workspace.select.a.date.for.details') }}</span>
      </div>
    </figure>
    <aside v-if="detail" :aria-label="tr('ui.workspace.daily.details')">
      <header><h3>{{ tr('ui.workspace.daily.details') }}</h3><button type="button" @click="selected = days.length - 1">{{ tr('ui.workspace.today') }}</button></header>
      <time :datetime="detail.day">{{ detail.day }}</time>
      <dl>
        <div v-for="(label, key) in metrics" :key="key" :class="key">
          <dt>{{ label }}</dt>
          <dd>{{ detail[key]?.toLocaleString() ?? tr('ui.workspace.not.collected') }}</dd>
        </div>
      </dl>
      <p>{{ tr('ui.workspace.views.per.user') }} <strong>{{ detail.visitors && detail.views != null ? (detail.views / detail.visitors).toFixed(1) + tr('ui.workspace.views.alt') : '—' }}</strong></p>
    </aside>
  </div>
</template>

<style scoped>
.trend { display: grid; grid-template-columns: minmax(0, 1fr) minmax(228px, 26%); gap: 16px; }
figure, aside { min-width: 0; margin: 0; padding: 20px; border: 1px solid var(--color-border); border-radius: var(--card-radius); box-shadow: var(--shadow-raised); background: var(--color-bg-surface); }
figcaption, header, .caption, dl div, p { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; }
h3 { margin: 0; font-size: 16px; }
.views { color: var(--color-accent); }
.visitors { color: var(--series-two); }
.newUsers { color: var(--series-three); }
.plot { position: relative; height: 180px; margin: 32px 14px 40px 44px; font-variant-numeric: tabular-nums; }
.guide { position: absolute; width: 100%; border-top: 1px dashed var(--color-border); }
.guide span, .targets span { position: absolute; color: var(--color-text-secondary); font-size: 11px; white-space: nowrap; }
.guide span { right: calc(100% + 10px); transform: translateY(-50%); }
svg, .targets { position: absolute; inset: 0; width: 100%; height: 100%; }
.targets { display: flex; }
.targets button { position: relative; flex: 1; border: 0; background: transparent; padding: 0; min-width: 0; color: inherit; cursor: pointer; }
.targets span { top: calc(100% + 10px); left: 50%; transform: translateX(-50%); }
.targets [aria-pressed="true"]::before { content: ''; position: absolute; inset: 0 50% 0 auto; border-right: 1px dashed currentColor; opacity: .55; }
.plot i { position: absolute; transform: translate(-50%, -50%); width: 7px; height: 7px; border-radius: 50%; border: 2px solid currentColor; background: white; pointer-events: none; }
.plot .picked { width: 12px; height: 12px; background: currentColor; border-color: white; box-shadow: 0 0 0 2px currentColor; }
.caption, time, p { color: var(--color-text-secondary); font-size: 12px; }
header button { padding: 4px; color: var(--color-accent); background: none; border: 0; cursor: pointer; font-size: 12px; }
time { display: block; margin-top: 8px; }
dl { margin: 16px 0; }
dl div { padding: 11px 0; border-bottom: 1px solid var(--color-border); }
dt::before { content: ''; display: inline-block; width: 8px; height: 8px; background: currentColor; border-radius: 3px; margin-right: 8px; }
dd, strong { margin: 0; color: var(--color-text-primary); font-variant-numeric: tabular-nums; }
dd { font-weight: 650; font-size: 17px; }
p { margin: 0; }
@media (max-width: 1080px) { .trend { grid-template-columns: 1fr; } }
@media (max-width: 540px) {
  figure, aside { padding: 14px; }
  .plot { margin-left: 32px; height: 145px; }
  .targets span { font-size: 10px; }
  .targets button:nth-child(even):not(:last-child) span { visibility: hidden; }
}
</style>
