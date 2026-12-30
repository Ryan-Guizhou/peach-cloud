<script setup lang="ts">
import { computed } from 'vue'
import {
  CheckCircleFilled, ClockCircleOutlined, CloseCircleFilled, EditOutlined,
  MinusCircleOutlined, PauseCircleFilled, SyncOutlined,
} from '@ant-design/icons-vue'

const props = defineProps<{ value: unknown; tone?: 'success' | 'error' }>()
const icons = {
  success: CheckCircleFilled, error: CloseCircleFilled, pending: ClockCircleOutlined,
  active: SyncOutlined, paused: PauseCircleFilled, draft: EditOutlined, neutral: MinusCircleOutlined,
}
const tone = computed(() => {
  if (props.tone) return props.tone
  const key = String(props.value).toUpperCase()
  if (['1', 'ENABLE', 'ENABLED', 'ACTIVE', 'ONLINE', 'PUBLISHED', 'READ', 'SUCCESS', 'SUCCEEDED', 'SYNCED'].includes(key)) return 'success'
  if (['FAILED', 'ERROR', 'UPLOAD_FAILED', 'TIMED_OUT', 'DEAD', 'OFFLINE'].includes(key)) return 'error'
  if (['PENDING', 'UPLOAD_PENDING', 'CREATED', 'QUEUED', 'RETRY_WAIT', 'UNREAD'].includes(key)) return 'pending'
  if (key === 'RUNNING') return 'active'
  if (key === 'PAUSED') return 'paused'
  if (key === 'DRAFT') return 'draft'
  return 'neutral'
})
</script>

<template>
  <span class="status-badge" :class="'status-badge--' + tone">
    <component :is="icons[tone]" aria-hidden="true" />
    <slot />
  </span>
</template>

<style scoped>
.status-badge {
  display: inline-flex;
  align-items: center;
  vertical-align: middle;
  gap: 6px;
  padding: 3px 9px;
  border-radius: 7px;
  font-size: 13px;
  font-weight: 550;
  line-height: 20px;
  white-space: nowrap;
  color: #505f76;
  background: #edf1f6;
}
.status-badge--success { background: #e6f7ef; color: #08704d; }
.status-badge--error { background: #ffeded; color: #b02b41; }
.status-badge--pending, .status-badge--paused { background: #fff4dc; color: #895400; }
.status-badge--active { background: var(--color-bg-soft); color: var(--color-accent); }
</style>
