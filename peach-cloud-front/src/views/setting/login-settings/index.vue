<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import {
  Alert as AAlert, Button as AButton, Card as ACard, RadioButton as ARadioButton,
  RadioGroup as ARadioGroup, Space as ASpace, Switch as ASwitch, message,
} from 'ant-design-vue'
import { fetchLoginPolicy, previewCaptcha, saveLoginPolicy, type LoginPolicy } from '../../../api/auth'
import { tr } from '../../../composables/translations'
import { usePermission } from '../../../composables/usePermission'

const { hasPermission } = usePermission()
const policy = ref<LoginPolicy>()
const busy = ref(false)
const error = ref('')
const preview = ref<string[]>([])
let disposed = false
onUnmounted(() => { disposed = true })

async function run(action: 'load' | 'save' | 'preview') {
  if (busy.value) return
  busy.value = true
  error.value = ''
  preview.value = []
  try {
    if (action === 'load') {
      policy.value = await fetchLoginPolicy()
    } else if (policy.value && action === 'save' && hasPermission('loginSettings:update')) {
      await saveLoginPolicy(policy.value)
      if (!disposed) message.success(tr('ui.login.saved'))
    } else if (policy.value && action === 'preview') {
      const data = await previewCaptcha(policy.value.type)
      preview.value = [data.picClickpromptBase64, data.picClickBase64 ?? data.slidingOriginalImageBase64]
        .filter((image): image is string => !!image)
    }
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : tr('ui.http.request.failed')
  } finally {
    busy.value = false
  }
}
onMounted(() => run('load'))
</script>

<template>
  <a-card :title="tr('menu.M0039')" :loading="busy && !policy">
    <a-alert v-if="error" class="policy-error" type="error" :message="error" show-icon />
    <a-space v-if="policy" direction="vertical" size="large">
      <a-space>
        <a-switch v-model:checked="policy.enabled" :disabled="busy || !hasPermission('loginSettings:update')" @change="preview = []" />
        {{ tr('ui.login.enable') }}
      </a-space>
      <a-radio-group v-model:value="policy.type" :disabled="!policy.enabled || busy || !hasPermission('loginSettings:update')" @change="preview = []">
        <a-radio-button value="BLOCKPUZZLE">{{ tr('ui.login.slider') }}</a-radio-button>
        <a-radio-button value="CLICKWORD">{{ tr('ui.login.click') }}</a-radio-button>
      </a-radio-group>
      <a-button v-if="policy.enabled" :disabled="busy" @click="run('preview')">{{ tr('ui.login.preview') }}</a-button>
      <div v-if="preview.length">
        <img v-for="(image, i) in preview" :key="i" class="preview" :src="'data:image/png;base64,' + image" :alt="tr('ui.login.preview')" />
      </div>
      <a-space>
        <a-button :disabled="busy" @click="run('load')">{{ tr('ui.login.cancel') }}</a-button>
        <a-button v-if="hasPermission('loginSettings:update')" type="primary" :loading="busy" @click="run('save')">{{ tr('ui.login.save') }}</a-button>
      </a-space>
    </a-space>
    <a-button v-else @click="run('load')">{{ tr('ui.login.retry') }}</a-button>
  </a-card>
</template>

<style scoped>
.preview { display: block; max-width: 100%; width: 320px; }
.policy-error { margin-bottom: 16px; }
</style>
