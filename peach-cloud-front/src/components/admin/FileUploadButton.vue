<script setup lang="ts">
import { Button as AButton } from 'ant-design-vue'
import { computed, ref } from 'vue'
import { message } from 'ant-design-vue'
import { uploadFile } from '../../api/file'
import { usePermission } from '../../composables/usePermission'
import { tr } from '../../composables/translations'

const props = defineProps<{ target?: { instanceId: string; path: string }; disabled?: boolean }>()
const emit = defineEmits<{ uploaded: []; busy: [value: boolean] }>()
const { hasPermission } = usePermission()
const allowed = computed(() => hasPermission(props.target
  ? 'POST:/api/file/internal/storage/browser/*/upload'
  : 'POST:/api/file/internal/upload'))
const picker = ref<HTMLInputElement>()
const busy = ref(false)

async function submit(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || !allowed.value || props.disabled || busy.value) return
  if (!file.size || file.size > 20 * 1024 * 1024) {
    message.warning(tr('ui.file.upload.size'))
    return
  }
  busy.value = true
  emit('busy', true)
  try {
    await uploadFile(file, props.target)
    message.success(tr('ui.file.upload.done'))
    emit('uploaded')
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.file.upload.failed'))
  } finally {
    busy.value = false
    emit('busy', false)
  }
}
</script>

<template>
  <template v-if="allowed">
    <input ref="picker" type="file" hidden @change="submit" />
    <a-button type="primary" :loading="busy" :disabled="disabled" @click="picker?.click()">
      {{ tr('ui.file.upload') }}
    </a-button>
  </template>
</template>
