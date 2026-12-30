<script setup lang="ts">
import { SearchOutlined, UndoOutlined } from '@ant-design/icons-vue'
import { Button as AButton, Space as ASpace } from 'ant-design-vue'
import { tr } from '../../composables/translations'

defineProps<{ loading: boolean }>()
defineEmits<{ reset: [] }>()
</script>

<template>
  <a-space>
    <a-button type="primary" html-type="submit" :loading="loading"><template #icon><SearchOutlined /></template>{{ tr('ui.shell.search') }}</a-button>
    <a-button :disabled="loading" @click="$emit('reset')"><template #icon><UndoOutlined /></template>{{ tr('ui.shell.reset') }}</a-button>
  </a-space>
</template>
