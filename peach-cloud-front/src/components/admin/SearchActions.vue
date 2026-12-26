<script setup lang="ts">
import { Button as AButton, Space as ASpace } from 'ant-design-vue'
import { tr } from '../../composables/translations'

defineProps<{ loading: boolean }>()
defineEmits<{ reset: [] }>()
</script>

<template>
  <a-space>
    <a-button type="primary" html-type="submit" :loading="loading">{{ tr('ui.shell.search') }}</a-button>
    <a-button :disabled="loading" @click="$emit('reset')">{{ tr('ui.shell.reset') }}</a-button>
  </a-space>
</template>
