<script setup lang="ts">
import { Button as AButton, Result as AResult, Skeleton as ASkeleton } from 'ant-design-vue'
import { locale, tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { useRoute } from 'vue-router'
import { fetchRuntimeSnapshot, type Metrics, type Section } from '../../../api/monitor'
import AdminLayout from '../../../layouts/admin/index.vue'
import { usePermission } from '../../../composables/usePermission'
import { useAuthStore } from '../../../stores/auth'
import { localizedPanels, sample, numeric, format, type Sample } from './panels'

const auth = useAuthStore()
const { hasPermission, hasAnyPermission } = usePermission()
const allowed = computed(() => hasPermission('runtimeMonitor:view') && hasAnyPermission(['GET:/api/monitor/snapshot', 'GET:/api/monitor/*']))
const route = useRoute()
const panels = computed(localizedPanels)
const current = computed<Section>(() => {
  const key = route.path.split('/')[2] as Section
  return Object.prototype.hasOwnProperty.call(panels.value, key) ? key : 'server'
})
const panel = computed(() => panels.value[current.value])
const auto = ref(true)
const busy = ref(false)
const error = ref('')
const search = ref('')
const selected = ref(tr('ui.monitor.overview'))
const history = shallowRef<Sample[]>([])
const latest = computed(() => history.value[history.value.length - 1])
const data = computed<Metrics>(() => latest.value?.data ?? {})
const nav = computed(() => [tr('ui.monitor.overview'), ...panel.value.groups.map(g => g[0]), panel.value.trend[0],
  ...panel.value.tables.map(t => t[1])].filter(text => text.toLowerCase().includes(search.value.trim().toLowerCase())))
function jump(title: string) {
  selected.value = title
  document.getElementById('metric-'+title)?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
}
function rows(key: string): Metrics[] {
  const value = data.value[key]
  return Array.isArray(value) ? value : []
}
const time = (t: number) => new Date(t).toLocaleTimeString(locale.value.replace('_', '-'), { hour12: false })
const chart = computed(() => {
  const [title, first, second] = panel.value.trend
  const points = history.value.map(item => ({
    time: item.time, values: [numeric(item.data[first[0]]), numeric(item.data[second[0]])],
  })).filter(item => item.values.every(n => Number.isFinite(n) && n >= 0))
  const max = Math.max(1, ...points.flatMap(p => p.values))
  const last = points[points.length-1]
  const lines = [first, second].map((field, i) => ({
    name: field[1], value: format(data.value[field[0]], field[2]), color: i ? 'var(--series-two)' : 'var(--color-accent)',
    path: points.map(p => (p.time-points[0].time)*1000/Math.max(1,last.time-points[0].time)+','+(170-160*p.values[i]/max)).join(' '),
  }))
  return { title, points, lines, max: format(max,first[2]), last }
})

let request: AbortController | undefined
async function load() {
  if (!allowed.value || busy.value || document.hidden) return
  const controller = new AbortController()
  request = controller
  busy.value = true
  const key = current.value
  try {
    const snapshot = await fetchRuntimeSnapshot(key, controller.signal)
    if (controller.signal.aborted) return
    const raw = key === 'server' ? snapshot.hostInfo : key === 'jvm' ? snapshot.jvmInfo
      : key === 'database' ? snapshot.databaseInfo : snapshot.middlewareInfo?.[key]
    if (!raw || !raw.status) throw new Error(tr('ui.monitor.no.monitoring.data.received.yet'))
    if (raw.status === 'not_configured') throw new Error(tr('ui.monitor.this.instance.is.not.configured.for.monitoring'))
    if (raw.status === 'down') throw new Error(tr('ui.monitor.connection.or.collection.failed.check.the.service'))
    if (!panel.value.cards.some(([field]) => raw[field] != null)) {
      throw new Error(tr('ui.monitor.no.detailed.metrics.returned.check.the.monitoring'))
    }
    const point = sample(key, Number(snapshot.timestamp), raw, latest.value)
    const sameInstance = key !== 'server' || latest.value?.data.hostName === raw.hostName
    history.value = sameInstance ? [...history.value.slice(-29), point] : [point]
    error.value = ''
  } catch (cause) {
    if (controller.signal.aborted) return
    history.value = []
    error.value = cause instanceof Error ? cause.message : tr('ui.monitor.metric.collection.failed')
  } finally {
    if (!controller.signal.aborted) busy.value = false
  }
}
function reset() {
  request?.abort()
  history.value = []
  selected.value = tr('ui.monitor.overview')
  search.value = error.value = ''
  busy.value = false
  void load()
}
watch(panel, () => { selected.value = tr('ui.monitor.overview') })
watch([current, allowed, () => auth.session?.token, () => auth.session?.orgId], reset, { immediate: true })
function tick() {
  if (auto.value) void load()
}
const interval = window.setInterval(tick, 15000)
document.addEventListener('visibilitychange', tick)
onBeforeUnmount(() => {
  request?.abort()
  window.clearInterval(interval)
  document.removeEventListener('visibilitychange', tick)
})
</script>

<template>
  <AdminLayout>
    <a-result v-if="!allowed" status="403" :title="tr('ui.monitor.missing.monitoring.or.snapshot.permission')" />
    <div v-else class="monitor">
      <div class="layout">
        <aside>
          <input v-model="search" type="search" :aria-label="tr('ui.monitor.search.monitoring.sections')" :placeholder="tr('ui.monitor.search.sections')" />
          <button v-for="title in nav" :key="title" :aria-pressed="selected === title" :disabled="!latest" @click="jump(title)">
            {{ title }}
          </button>
          <small v-if="!nav.length">{{ tr('ui.monitor.no.matching.sections') }}</small>
        </aside>
        <main :aria-busy="busy">
          <header :id="'metric-' + tr('ui.monitor.overview')">
            <h3>{{ panel.title }} {{ tr('ui.monitor.overview.alt') }}</h3>
            <span v-if="latest" class="state" :class="{ partial: data.status === 'partial' }">
              {{ data.status === 'partial' ? tr('ui.monitor.some.metrics.unavailable') : tr('ui.monitor.collecting.normally') }} · {{ time(latest.time) }}
            </span>
            <label><input v-model="auto" type="checkbox" /> {{ tr('ui.monitor.refresh.every.15.seconds') }}</label>
            <a-button size="small" :loading="busy" @click="load">{{ tr('ui.shell.refresh') }}</a-button>
          </header>
          <a-result v-if="error" status="warning" :title="error">
            <template #extra><a-button :loading="busy" @click="load">{{ tr('ui.log.retry') }}</a-button></template>
          </a-result>
          <a-skeleton v-else-if="!latest" active />
          <div v-else class="grid">
            <article v-for="([key, title, unit], i) in panel.cards" :key="key" class="card">
              <div><b>{{ ['◈','▤','⇅','∿'][i] }}</b>{{ title }}</div>
              <strong>{{ format(data[key], unit) }}</strong>
              <small v-if="key === 'memory' && current === 'server'">{{ format(data.used,'bytes') }} / {{ format(data.total,'bytes') }}</small>
              <small v-if="key === 'used_memory'">{{ data.maxmemory === tr('ui.monitor.unlimited') ? tr('ui.monitor.no.memory.limit') : tr('ui.monitor.limit') + format(data.maxmemory,'bytes') }}</small>
              <progress v-if="key === 'used_memory' && numeric(data.maxmemory) > 0 && numeric(data.used_memory) >= 0"
                :value="numeric(data.used_memory)" :max="numeric(data.maxmemory)" />
              <progress v-if="unit === 'percent' && numeric(data[key]) >= 0" :value="numeric(data[key])" max="100" />
            </article>
            <article v-for="([title, fields], i) in panel.groups" :id="'metric-'+title" :key="title"
              :class="panel.groups.length % 2 && i === panel.groups.length-1 ? 'full' : 'half'">
              <h3>{{ title }}</h3>
              <dl>
                <template v-for="[key, label, unit] in fields" :key="key">
                  <dt>{{ label }}</dt><dd>{{ format(data[key], unit) }}</dd>
                </template>
              </dl>
            </article>
            <article :id="'metric-'+chart.title" class="full">
              <h3>{{ chart.title }} <small>{{ tr('ui.monitor.last') }} {{ chart.points.length }} {{ tr('ui.monitor.valid.samples') }}</small></h3>
              <div class="legend">
                <span v-for="line in chart.lines" :key="line.name" :style="{color:line.color}">● {{ line.name }}　{{ line.value }}</span>
              </div>
              <div v-if="chart.points.length > 0" class="plot">
                <small>{{ chart.max }}</small>
                <svg viewBox="0 0 1000 170" preserveAspectRatio="none" role="img" :aria-label="chart.title">
                  <g v-for="line in chart.lines" :key="line.name">
                    <circle v-if="chart.points.length === 1" cx="500" :cy="line.path.split(',')[1]" r="5" :fill="line.color" />
                    <polygon v-else :points="'0,170 '+line.path+' 1000,170'" :fill="line.color" fill-opacity=".08" />
                    <polyline :points="line.path" fill="none" :stroke="line.color" stroke-width="2" vector-effect="non-scaling-stroke" />
                  </g>
                </svg>
                <small>{{ time(chart.points[0].time) }}</small><small>{{ time(chart.last.time) }}</small>
              </div>
              <p v-else>{{ data.status === 'partial' ? tr('ui.monitor.not.enough.valid.samples') : tr('ui.monitor.collecting.data.rates.require.two.snapshots') }}</p>
            </article>
            <article v-for="[key,title,fields] in panel.tables" :id="'metric-'+title" :key="key" class="full">
              <h3>{{ title }}</h3>
              <div v-if="rows(key).length" class="scroll">
                <table>
                  <thead><tr><th v-for="field in fields" :key="field[0]">{{ field[1] }}</th></tr></thead>
                  <tbody><tr v-for="(row, i) in rows(key)" :key="i">
                    <td v-for="[id,,unit] in fields" :key="id">{{ format(row[id], unit) }}</td>
                  </tr></tbody>
                </table>
              </div>
              <p v-else>{{ data[key] ? tr('ui.monitor.no.records') : tr('ui.monitor.no.details.collected') }}</p>
            </article>
          </div>
        </main>
      </div>
    </div>
  </AdminLayout>
</template>

<style scoped src="./monitor.css"></style>
