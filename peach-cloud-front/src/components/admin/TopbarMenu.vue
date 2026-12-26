<script setup lang="ts">
import { ref, watch } from 'vue'

defineProps<{ label: string; hover?: boolean }>()
const open = defineModel<boolean>('open', { default: false })
const root = ref<HTMLElement>()
const trigger = ref<HTMLButtonElement>()
let pinned = false

function close() {
  pinned = false
  open.value = false
}

function outside(event: PointerEvent) {
  if (event.target instanceof Node && !root.value?.contains(event.target)) close()
}

function show() {
  open.value = true
}

function toggle() {
  if (pinned) return close()
  pinned = true
  show()
}

function pointerLeave() {
  if (!pinned && !root.value?.contains(document.activeElement)) close()
}

function leave(event: FocusEvent) {
  if (!(event.relatedTarget instanceof Node && root.value?.contains(event.relatedTarget))) close()
}

function dismiss() {
  close()
  trigger.value?.focus()
}

watch(open, (visible, _, onCleanup) => {
  if (!visible) {
    pinned = false
    return
  }
  document.addEventListener('pointerdown', outside)
  onCleanup(() => document.removeEventListener('pointerdown', outside))
})
</script>

<template>
  <div ref="root" class="topbar-menu" @focusout="leave" @keydown.esc="dismiss"
    @pointerenter="hover && $event.pointerType === 'mouse' && show()"
    @pointerleave="pointerLeave">
    <button ref="trigger" class="topbar-trigger" type="button" :title="label" :aria-label="label" :aria-expanded="open" @click="toggle">
      <slot name="trigger" />
    </button>
    <div v-if="open" class="topbar-panel">
      <slot :close="dismiss" />
    </div>
  </div>
</template>

<style scoped>
.topbar-menu { position: relative; }
.topbar-trigger {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  padding: 0;
  border: 0;
  border-radius: 50%;
  color: var(--color-text-secondary);
  background: transparent;
  cursor: pointer;
}
.topbar-trigger:hover, .topbar-trigger[aria-expanded="true"] { color: var(--color-accent); background: var(--color-bg-soft); }
.topbar-panel {
  position: absolute;
  z-index: 30;
  top: 100%;
  right: 0;
  width: min(224px, calc(100vw - 80px));
  padding: 8px;
  background: #fff;
  border-radius: var(--card-radius);
  max-height: calc(100dvh - 96px);
  overflow-y: auto;
  border: 1px solid var(--color-border);
  box-shadow: 0 10px 32px #1b38551a;
}
@media (max-width: 640px) {
  .topbar-menu { position: static; }
  .topbar-panel { right: 12px; width: min(280px, calc(100vw - 24px)); }
  .topbar-trigger { height: 42px; width: 42px; }
}
</style>
