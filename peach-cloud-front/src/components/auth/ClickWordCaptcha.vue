<script setup lang="ts">
import { Button as AButton, Space as ASpace } from 'ant-design-vue'
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { fetchLoginCaptcha, verifyLoginCaptcha } from '../../api/auth'
import { tr } from '../../composables/translations'
import type { CaptchaChallenge } from '../../types/auth'
import { buildCaptchaPointPayload, encryptCaptchaPayload } from '../../utils/captcha-aes'

const emit = defineEmits<{ verified: [receipt: string] }>()
const challenge = ref<CaptchaChallenge>()
const points = ref<{ x: number, y: number }[]>([])
const busy = ref(false)
let disposed = false
const error = ref('')

async function refresh() {
  if (disposed || busy.value) return
  busy.value = true
  challenge.value = undefined
  points.value = []
  error.value = ''
  try {
    const data = await fetchLoginCaptcha('CLICKWORD')
    if (disposed) return
    if (!data.picClickBase64 || !data.picClickpromptBase64 || !data.secretKey || !data.token) {
      throw new Error(tr('ui.shell.verification.challenge.unavailable'))
    }
    challenge.value = data
  } catch (cause) {
    if (disposed) return
    error.value = cause instanceof Error ? cause.message : tr('ui.shell.verification.failed')
  } finally {
    busy.value = false
  }
}

async function select(event: MouseEvent) {
  const data = challenge.value
  if (!data?.secretKey || busy.value) return
  const image = event.currentTarget as HTMLImageElement
  const rect = image.getBoundingClientRect()
  if (!image.naturalWidth || !rect.width || !rect.height) return
  points.value.push({ x: (event.clientX - rect.left) / rect.width, y: (event.clientY - rect.top) / rect.height })
  if (points.value.length < 3) return
  busy.value = true
  try {
    const key = data.secretKey
    const answers = await Promise.all(points.value.map(point => encryptCaptchaPayload(
      buildCaptchaPointPayload(key, Math.round(point.x * image.naturalWidth), Math.round(point.y * image.naturalHeight)), key)))
    if (disposed) return
    const result = await verifyLoginCaptcha({ captchaType: 'CLICKWORD', token: data.token, answer: JSON.stringify(answers) })
    if (disposed) return
    if (!result.captchaVerification) throw new Error(tr('ui.shell.missing.verification.token'))
    emit('verified', result.captchaVerification)
  } catch (cause) {
    if (disposed) return
    busy.value = false
    await refresh()
    error.value ||= cause instanceof Error ? cause.message : tr('ui.shell.verification.failed')
  } finally {
    busy.value = false
  }
}
onBeforeUnmount(() => { disposed = true })
onMounted(refresh)
</script>

<template>
  <section :aria-busy="busy">
    <template v-if="challenge">
      <img :src="'data:image/png;base64,' + challenge.picClickpromptBase64" :alt="tr('ui.login.click')" />
      <div class="target">
        <img :src="'data:image/png;base64,' + challenge.picClickBase64" :alt="tr('ui.login.click')" draggable="false" @click="select" />
        <span v-for="(p, i) in points" :key="i" :style="{ left: p.x * 100 + '%', top: p.y * 100 + '%' }">{{ i + 1 }}</span>
      </div>
    </template>
    <div v-if="error" class="form-alert" role="alert">{{ error }}</div>
    <a-space>
      <a-button type="link" :disabled="busy" @click="refresh">{{ tr('ui.login.refresh') }}</a-button>
      <a-button type="link" :disabled="busy || !points.length" @click="points = []">{{ tr('ui.login.reset') }}</a-button>
    </a-space>
  </section>
</template>

<style scoped>
img { display: block; width: 100%; }
.target { position: relative; cursor: crosshair; overflow: hidden; border-radius: 8px; }
.target span { position: absolute; transform: translate(-50%, -50%); pointer-events: none; background: #195fc8; color: white; border: 2px solid white; width: 25px; line-height: 21px; text-align: center; border-radius: 50%; }
</style>
