<script setup lang="ts">
import {
  Alert as AAlert,
  Button as AButton,
  DatePicker as ADatePicker,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  InputNumber as AInputNumber,
  Modal as AModal,
  Select as ASelect,
  Textarea as ATextarea,
} from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, reactive, ref, watch } from 'vue'
import { message, type FormInstance } from 'ant-design-vue'
import { fetchHandlers, previewCron, saveJob } from '../../../api/scheduler'
import type { SchedulerHandler, SchedulerJob, SchedulerJobSave } from '../../../types/scheduler'
import { defaultJob, errorText, options, scheduleLabels } from '../shared'

const props = defineProps<{ open: boolean; job?: SchedulerJob }>()
const emit = defineEmits<{ close: []; saved: [] }>()
const form = reactive<SchedulerJobSave>(defaultJob())
const formRef = ref<FormInstance>()
const handlers = ref<SchedulerHandler[]>([])
const handlerLoading = ref(false)
const saving = ref(false)
const previewing = ref(false)
const preview = ref<string[]>([])
const failure = ref('')
const applications = computed(() => [...new Set(handlers.value.map(item => item.applicationName))].map(value => ({ value, label: value })))
const handlerOptions = computed(() => handlers.value.filter(item => item.applicationName === form.applicationName).map(item => ({ value: item.handlerName, label: item.handlerName })))
let generation = 0
watch(() => props.open, async (open) => {
  const current = ++generation
  if (!open) return
  Object.keys(form).forEach(key => Reflect.deleteProperty(form, key))
  Object.assign(form, defaultJob())
  if (props.job) {
    // 只复制保存契约字段，避免提交状态、审计人等运行时属性。
    for (const key of [...Object.keys(defaultJob()), 'description', 'intervalSeconds', 'startAt']) {
      if (key in props.job) Reflect.set(form, key, Reflect.get(props.job, key))
    }
  }
  failure.value = ''
  preview.value = []
  formRef.value?.clearValidate()
  handlerLoading.value = true
  try {
    const result = await fetchHandlers()
    if (current === generation) handlers.value = result.filter(item => item.status === 'ONLINE')
  } catch (error: unknown) {
    if (current === generation) { handlers.value = []; failure.value = errorText(error) }
  } finally {
    if (current === generation) handlerLoading.value = false
  }
})
watch(() => [form.cronExpression, form.timeZone, form.scheduleType], () => { preview.value = [] })

const required = [{ required: true, get message() { return tr('ui.scheduler.enter.or.select.a.value') }, whitespace: true }]
const rules = {
  jobCode: required, jobName: required, applicationName: required, handlerName: required,
  timeZone: [{ required: true, validator: async () => {
    try { new Intl.DateTimeFormat('zh-CN', { timeZone: form.timeZone }) } catch { throw new Error(tr('ui.scheduler.enter.a.valid.iana.time.zone.such')) }
  } }],
  cronExpression: [{ validator: async () => { if (form.scheduleType === 'CRON' && !form.cronExpression?.trim()) throw new Error(tr('ui.scheduler.enter.a.quartz.cron.expression')) } }],
  intervalSeconds: [{ validator: async () => { if (form.scheduleType === 'FIXED_INTERVAL' && (!Number.isSafeInteger(form.intervalSeconds) || Number(form.intervalSeconds) < 1)) throw new Error(tr('ui.scheduler.enter.a.positive.number.of.seconds')) } }],
  startAt: [{ validator: async () => { if (form.scheduleType === 'ONE_TIME' && !form.startAt) throw new Error(tr('ui.scheduler.choose.an.execution.time')) } }],
  parametersJson: [{ validator: async () => { try { JSON.parse(form.parametersJson) } catch { throw new Error(tr('ui.scheduler.enter.valid.json')) } } }],
}

async function showPreview() {
  if (previewing.value) return
  previewing.value = true
  const expression = form.cronExpression ?? ''
  const timeZone = form.timeZone
  try {
    const result = await previewCron(expression, timeZone)
    if (expression === form.cronExpression && timeZone === form.timeZone) preview.value = result
  } catch (error: unknown) { message.error(errorText(error)) }
  finally { previewing.value = false }
}

async function submit() {
  if (saving.value) return
  try { await formRef.value?.validate() } catch { return }
  if (!handlers.value.some(item => item.applicationName === form.applicationName && item.handlerName === form.handlerName)) {
    failure.value = tr('ui.scheduler.select.a.registered.online.application.and.handler')
    return
  }
  saving.value = true
  failure.value = ''
  try {
    const payload = { ...form }
    if (payload.scheduleType !== 'CRON') delete payload.cronExpression
    if (payload.scheduleType !== 'FIXED_INTERVAL') delete payload.intervalSeconds
    await saveJob(payload, props.job?.id)
    message.success(tr('ui.scheduler.job.saved'))
    emit('saved')
  } catch (error: unknown) { failure.value = errorText(error) }
  finally { saving.value = false }
}
</script>

<template>
  <a-modal :open="open" :title="job ? tr('ui.scheduler.edit.scheduled.job') : tr('ui.scheduler.new.scheduled.job')" :width="760" :confirm-loading="saving" :closable="!saving" :mask-closable="false" :keyboard="!saving" :cancel-button-props="{ disabled: saving }" :ok-text="tr('ui.scheduler.save.job')" :cancel-text="tr('ui.scheduler.cancel')" @ok="submit" @cancel="emit('close')">
    <a-alert v-if="failure" type="error" show-icon :message="failure" class="form-alert" />
    <a-alert v-if="!handlerLoading && !handlers.length" type="warning" show-icon :message="tr('ui.scheduler.no.handlers.online.start.and.register.an')" class="form-alert" />
    <a-form ref="formRef" :model="form" :rules="rules" layout="vertical" :disabled="saving" novalidate>
      <div class="form-grid">
        <a-form-item :label="tr('ui.scheduler.job.code')" name="jobCode"><a-input v-model:value="form.jobCode" :maxlength="64" :disabled="Boolean(job)" /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.job.name')" name="jobName"><a-input v-model:value="form.jobName" :maxlength="128" /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.target.application')" name="applicationName"><a-select v-model:value="form.applicationName" :loading="handlerLoading" :options="applications" show-search @change="form.handlerName = ''" /></a-form-item>
        <a-form-item :label="tr('ui.monitor.processor')" name="handlerName"><a-select v-model:value="form.handlerName" :options="handlerOptions" :disabled="!form.applicationName" show-search /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.schedule.type')" name="scheduleType"><a-select v-model:value="form.scheduleType" :options="options(scheduleLabels)" /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.schedule.time.zone')" name="timeZone"><a-input v-model:value="form.timeZone" :maxlength="64" placeholder="Asia/Shanghai" /></a-form-item>
      </div>
      <a-form-item v-if="form.scheduleType === 'CRON'" :label="tr('ui.scheduler.quartz.cron.expression')" name="cronExpression" :extra="tr('ui.scheduler.use.six.or.seven.quartz.fields.e')">
        <a-input v-model:value="form.cronExpression" :maxlength="128" />
        <a-button :loading="previewing" class="preview-button" @click="showPreview">{{ tr('ui.scheduler.preview.next.5.triggers') }}</a-button>
        <ol v-if="preview.length"><li v-for="time in preview" :key="time">{{ time }}</li></ol>
      </a-form-item>
      <a-form-item v-if="form.scheduleType === 'FIXED_INTERVAL'" :label="tr('ui.scheduler.interval.seconds')" name="intervalSeconds"><a-input-number v-model:value="form.intervalSeconds" :min="1" :precision="0" /></a-form-item>
      <a-form-item :label="tr('ui.scheduler.start.time')" name="startAt" :extra="form.scheduleType === 'ONE_TIME' ? tr('ui.scheduler.required.for.one.time.jobs.uses.schedule') : tr('ui.scheduler.optional.uses.schedule.time.zone')">
        <a-date-picker v-model:value="form.startAt" show-time value-format="YYYY-MM-DDTHH:mm:ss" :placeholder="tr('ui.scheduler.select.date.and.time')" />
      </a-form-item>
      <div class="form-grid">
        <a-form-item :label="tr('ui.scheduler.misfire.policy')"><a-select v-model:value="form.misfirePolicy" :options="options({ FIRE_ONCE_NOW: tr('ui.scheduler.run.once.immediately'), SKIP: tr('ui.scheduler.skip.missed.runs') })" /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.concurrency.policy')"><a-select v-model:value="form.concurrencyPolicy" :options="options({ DISALLOW: tr('ui.scheduler.queue.sequentially'), ALLOW: tr('ui.scheduler.allow.concurrent.runs'), SKIP_IF_RUNNING: tr('ui.scheduler.skip.if.running') })" /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.execution.timeout.ms')" name="timeoutMs" :rules="[{ required: true, type: 'integer', min: 1000, max: 86400000, message: tr('ui.scheduler.enter.an.integer.from.1000.to.86400000') }]"><a-input-number v-model:value="form.timeoutMs" :min="1000" :max="86400000" :precision="0" /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.max.attempts.including.first.run')" name="maxAttempts" :rules="[{ required: true, type: 'integer', min: 1, max: 20, message: tr('ui.scheduler.enter.an.integer.from.1.to.20') }]"><a-input-number v-model:value="form.maxAttempts" :min="1" :max="20" :precision="0" /></a-form-item>
        <a-form-item :label="tr('ui.scheduler.retry.interval.seconds')" name="retryIntervalSeconds" :rules="[{ required: true, type: 'integer', min: 1, max: 86400, message: tr('ui.scheduler.enter.an.integer.from.1.to.86400') }]"><a-input-number v-model:value="form.retryIntervalSeconds" :min="1" :max="86400" :precision="0" /></a-form-item>
      </div>
      <a-form-item :label="tr('ui.scheduler.job.parameters.json')" name="parametersJson" :extra="tr('ui.scheduler.do.not.include.passwords.tokens.or.other')"><a-textarea v-model:value="form.parametersJson" :maxlength="16384" :auto-size="{ minRows: 4, maxRows: 12 }" /></a-form-item>
      <a-form-item :label="tr('ui.scheduler.job.description')"><a-textarea v-model:value="form.description" :maxlength="500" :auto-size="{ minRows: 2, maxRows: 5 }" /></a-form-item>
    </a-form>
  </a-modal>
</template>

<style scoped>
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 var(--space-4); }
.form-alert { margin-bottom: var(--space-4); }
.preview-button { margin-top: var(--space-2); }
:deep(textarea) { resize: none; }
@media (max-width: 600px) { .form-grid { grid-template-columns: 1fr; } }
</style>
