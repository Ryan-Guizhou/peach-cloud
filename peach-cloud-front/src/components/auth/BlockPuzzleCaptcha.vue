<script setup lang="ts">
import { tr } from '../../composables/translations'

import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

import { fetchLoginCaptcha, verifyLoginCaptcha } from '../../api/auth'
import { buildCaptchaPointPayload, encryptCaptchaPayload } from '../../utils/captcha-aes'

const props = defineProps<{
  captchaType: string
  disabled?: boolean
}>()

const emit = defineEmits<{
  verified: [captchaVerification: string]
  reset: []
}>()

const DISPLAY_WIDTH = 310
const PUZZLE_Y = 5

const loading = ref(false)
const verifying = ref(false)
const errorMessage = ref('')
const token = ref('')
const secretKey = ref('')
const backgroundBase64 = ref('')
const puzzleBase64 = ref('')
const naturalWidth = ref(DISPLAY_WIDTH)
const sliderOffset = ref(0)
let pointerId: number | undefined
let generation = 0
const unavailable = computed(() => props.disabled || loading.value || verifying.value || verified.value || !token.value)
const offset = computed(() => 'translateX(' + sliderOffset.value * 2 + '%)')
const verified = ref(false)

const backgroundStyle = computed(() => (
  backgroundBase64.value ? { backgroundImage: `url(data:image/png;base64,${backgroundBase64.value})` } : undefined
))
const puzzleStyle = computed(() => ({
  backgroundImage: puzzleBase64.value ? `url(data:image/png;base64,${puzzleBase64.value})` : undefined,
  transform: offset.value,
}))
const scaleRatio = computed(() => (
  naturalWidth.value > 0 ? naturalWidth.value / DISPLAY_WIDTH : 1
))

async function loadCaptcha(failure = '') {
  const request = ++generation
  pointerId = undefined
  loading.value = true
  errorMessage.value = failure
  token.value = ''
  secretKey.value = ''
  backgroundBase64.value = ''
  puzzleBase64.value = ''
  verified.value = false
  sliderOffset.value = 0
  emit('reset')
  try {
    const data = await fetchLoginCaptcha(props.captchaType)
    if (request !== generation) return
    if (!data.token || !data.secretKey || !data.slidingOriginalImageBase64 || !data.newSlidingBlockingImageBase64) {
      throw new Error(tr('ui.shell.verification.challenge.unavailable'))
    }
    const image = new Image()
    image.src = 'data:image/png;base64,' + data.slidingOriginalImageBase64
    await image.decode()
    if (request !== generation) return
    naturalWidth.value = image.naturalWidth
    token.value = data.token
    secretKey.value = data.secretKey
    backgroundBase64.value = data.slidingOriginalImageBase64
    puzzleBase64.value = data.newSlidingBlockingImageBase64
  } catch (error) {
    if (request !== generation) return
    errorMessage.value = error instanceof Error && !(error instanceof DOMException)
      ? error.message : tr('ui.shell.verification.challenge.unavailable')
  } finally {
    if (request === generation) loading.value = false
  }
}

const clampOffset = (value: number) => Math.max(0, Math.min(value, DISPLAY_WIDTH - 50))

function onPointerMove(event: PointerEvent) {
  if (event.pointerId !== pointerId) return
  const rect = (event.currentTarget as HTMLElement).getBoundingClientRect()
  if (rect.width) sliderOffset.value = clampOffset((event.clientX - rect.left) * DISPLAY_WIDTH / rect.width - 25)
}

function onPointerDown(event: PointerEvent) {
  if (unavailable.value || pointerId !== undefined || event.button !== 0) return
  const track = event.currentTarget as HTMLElement
  track.setPointerCapture(event.pointerId)
  pointerId = event.pointerId
  onPointerMove(event)
}

function cancelDrag(event: PointerEvent) {
  if (event.pointerId !== pointerId) return
  pointerId = undefined
  sliderOffset.value = 0
}

function onPointerUp(event: PointerEvent) {
  if (event.pointerId !== pointerId) return
  onPointerMove(event)
  pointerId = undefined
  void submitCaptcha()
}

function onKeyDown(event: KeyboardEvent) {
  if (unavailable.value || pointerId !== undefined) return
  const step = event.shiftKey ? 10 : 1
  switch (event.key) {
    case 'ArrowLeft': sliderOffset.value = clampOffset(sliderOffset.value - step); break
    case 'ArrowRight': sliderOffset.value = clampOffset(sliderOffset.value + step); break
    case 'Home': sliderOffset.value = 0; break
    case 'End': sliderOffset.value = clampOffset(DISPLAY_WIDTH); break
    case 'Enter':
    case ' ': if (!event.repeat) void submitCaptcha(); break
    default: return
  }
  event.preventDefault()
}

async function submitCaptcha() {
  if (unavailable.value || !secretKey.value) return
  const request = generation
  verifying.value = true
  errorMessage.value = ''
  try {
    const actualX = Math.round(sliderOffset.value * scaleRatio.value)
    const payload = buildCaptchaPointPayload(secretKey.value, actualX, PUZZLE_Y)
    const answer = await encryptCaptchaPayload(payload, secretKey.value)
    if (request !== generation) return
    const result = await verifyLoginCaptcha({
      captchaType: props.captchaType,
      token: token.value,
      answer,
    })
    if (request !== generation) return
    if (!result.captchaVerification) {
      throw new Error(tr('ui.shell.missing.verification.token'))
    }
    verified.value = true
    emit('verified', result.captchaVerification)
  } catch (error: unknown) {
    if (request !== generation) return
    await loadCaptcha(error instanceof Error ? error.message : tr('ui.shell.verification.failed'))
  } finally {
    verifying.value = false
  }
}

watch(() => props.captchaType, () => {
  void loadCaptcha()
})

onBeforeUnmount(() => { generation++ })

onMounted(() => {
  void loadCaptcha()
})
</script>

<template>
  <section class="captcha-panel" :aria-busy="loading || verifying">
    <header class="captcha-panel__header">
      <span>{{ tr('ui.shell.security.verification') }}</span>
      <button type="button" class="captcha-panel__refresh" :disabled="loading || verifying" @click="loadCaptcha()">
        {{ tr('ui.shell.refresh') }}
      </button>
    </header>

    <div class="captcha-panel__canvas" :class="{ 'is-verified': verified }">
      <div class="captcha-panel__background" :style="backgroundStyle" />
      <div class="captcha-panel__puzzle" :style="puzzleStyle" />
      <div v-if="loading" class="captcha-panel__mask">{{ tr('ui.shell.loading') }}</div>
      <div v-else-if="verified" class="captcha-panel__mask is-success">{{ tr('ui.shell.verified') }}</div>
    </div>

    <div
      class="captcha-slider"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="cancelDrag"
      @lostpointercapture="cancelDrag"
      role="slider"
      :tabindex="unavailable ? -1 : 0"
      :aria-disabled="unavailable"
      :aria-label="tr('ui.login.slider.instructions')"
      :aria-valuemin="0"
      :aria-valuemax="DISPLAY_WIDTH - 50"
      :aria-valuenow="Math.round(sliderOffset)"
      @keydown="onKeyDown"
    >
      <div class="captcha-slider__track" />
      <div class="captcha-slider__thumb" :style="{ transform: offset }">
        {{ verified ? 'OK' : '>>' }}
      </div>
    </div>

    <p v-if="errorMessage" class="captcha-panel__error" role="alert">{{ errorMessage }}</p>
  </section>
</template>

<style scoped>
.captcha-panel {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 12px;
  margin-top: 8px;
}

.captcha-panel__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: var(--color-text-muted);
  font-size: 12px;
}

.captcha-panel__refresh {
  border: 0;
  background: transparent;
  color: var(--color-accent);
  cursor: pointer;
}

.captcha-panel__canvas {
  position: relative;
  overflow: hidden;
  width: min(310px, 100%);
  aspect-ratio: 2;
  border: 1px solid var(--color-border);
  border-radius: 12px;
  background: var(--color-bg-soft);
}

.captcha-panel__background,
.captcha-panel__puzzle {
  position: absolute;
  inset: 0 auto auto 0;
  width: 100%;
  height: 100%;
  background-repeat: no-repeat;
  background-size: 100% 100%;
}

.captcha-panel__puzzle {
  width: calc(100% * 50 / 310);
  pointer-events: none;
}

.captcha-panel__mask {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.9);
  color: var(--color-text-muted);
  font-size: 13px;
}

.captcha-panel__mask.is-success {
  color: var(--color-success);
}

.captcha-slider {
  position: relative;
  width: min(310px, 100%);
  height: 40px;
  touch-action: none;
  user-select: none;
}

.captcha-slider__track {
  position: absolute;
  inset: 12px 0;
  border-radius: 999px;
  background: var(--color-border);
}

.captcha-slider__thumb {
  position: absolute;
  top: 0;
  left: 0;
  display: grid;
  width: calc(100% * 50 / 310);
  height: 40px;
  place-items: center;
  border: 1px solid var(--color-border-strong);
  border-radius: 999px;
  background: var(--color-bg-soft);
  color: var(--color-accent);
  cursor: grab;
}

.captcha-panel__error {
  margin: 0;
  color: var(--color-danger);
  font-size: 12px;
}
</style>
