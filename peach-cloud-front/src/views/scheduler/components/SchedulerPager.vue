<script setup lang="ts">
import { Button as AButton, Space as ASpace } from 'ant-design-vue'
import { tr } from '../../../composables/translations'

defineProps<{ page: number; count: number; pageSize: number; loading: boolean }>()
defineEmits<{ change: [page: number] }>()
</script>

<template>
  <div class="scheduler-pager">
    <span>{{ tr('ui.scheduler.page') }} {{ page }} {{ tr('ui.scheduler.records.on.page') }} {{ count }} {{ tr('ui.scheduler.records') }}</span>
    <a-space>
      <a-button :disabled="loading || page <= 1" @click="$emit('change', page - 1)">{{ tr('ui.scheduler.previous') }}</a-button>
      <a-button :disabled="loading || count < pageSize" @click="$emit('change', page + 1)">{{ tr('ui.scheduler.next') }}</a-button>
    </a-space>
  </div>
</template>

<style scoped>
.scheduler-pager { display: flex; justify-content: space-between; gap: var(--space-4); flex-wrap: wrap; align-items: center; margin-top: var(--space-4); color: var(--color-text-secondary); }
</style>
