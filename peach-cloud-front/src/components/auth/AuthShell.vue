<script setup lang="ts">
import LanguagePicker from '../LanguagePicker.vue'
import { tr } from '../../composables/translations'
import PeachCloudLogo from './PeachCloudLogo.vue'

defineProps<{
  systemName?: string
  systemDescription?: string
  logoUrl?: string
  logoDarkUrl?: string
  copyrightText?: string
  icpLicense?: string
}>()

</script>

<template>
  <div class="auth-shell">
    <aside class="hero-panel">
      <div class="hero-panel__brand">
        <PeachCloudLogo :logo-url="logoUrl" :logo-dark-url="logoDarkUrl" :brand-name="systemName" />
      </div>

      <div class="hero-copy">
        <h1>{{ systemName || 'Peach Cloud' }}</h1>
        <p>{{ systemDescription || tr('ui.shell.manage.data.permissions.and.operations.in.one') }}</p>
      </div>
      <div class="hero-grid" />
      <div class="hero-glow hero-glow--top" />
      <div class="hero-glow hero-glow--bottom" />
    </aside>

    <main class="form-panel">
      <LanguagePicker class="auth-language" />
      <div class="form-wrap form-wrap--wide">
        <div class="mobile-brand">
          <PeachCloudLogo :compact="true" :logo-url="logoUrl" :logo-dark-url="logoDarkUrl" :brand-name="systemName" />
        </div>
        <slot />
        <footer v-if="copyrightText || icpLicense" class="auth-footer">
          <span v-if="copyrightText">{{ copyrightText }}</span>
          <span v-if="icpLicense">{{ icpLicense }}</span>
        </footer>
      </div>
    </main>
  </div>
</template>

<style scoped>
.form-panel { position:relative; padding-top:76px; }
.auth-language { position:absolute; top:22px; right:clamp(16px,3vw,44px); }
.hero-panel { justify-content:flex-start; }
.hero-copy { margin:auto 0; padding-bottom:56px; max-width:32rem; }
.hero-copy h1 { font-size:clamp(38px,4vw,62px); line-height:1.15; overflow-wrap:anywhere; }
.hero-copy p { line-height:1.8; }
.auth-footer { display:flex; flex-wrap:wrap; gap:6px 14px; margin-top:32px; color:var(--color-text-muted); font-size:12px; }
</style>
