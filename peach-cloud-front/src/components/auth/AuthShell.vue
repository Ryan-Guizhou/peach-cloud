<script setup lang="ts">
import { computed } from 'vue'
import { languages, locale, setLocale, t, tr } from '../../composables/translations'
import PeachCloudLogo from './PeachCloudLogo.vue'

defineProps<{
  systemName?: string
  systemDescription?: string
  isTyping?: boolean
  showPassword?: boolean
  passwordLength?: number
}>()

const selectedLanguage = computed({ get: () => locale.value, set: setLocale })
</script>

<template>
  <div class="auth-shell">
    <aside class="hero-panel">
      <div class="hero-panel__brand">
        <PeachCloudLogo />
      </div>

      <div class="hero-copy">
        <span class="hero-copy__eyebrow">{{ tr('ui.shell.peach.cloud.control.panel') }}</span>
        <h1>{{ tr('ui.shell.one.workspace.for.your.team.and.business') }}</h1>
        <p>{{ systemDescription || tr('ui.shell.manage.data.permissions.and.operations.in.one') }}</p>
      </div>

      <ul class="hero-features" :aria-label="tr('ui.shell.platform.features')">
        <li><strong>{{ tr('ui.shell.identity') }}</strong><span>{{ tr('ui.shell.manage.accounts.and.organizations.in.one.place') }}</span></li>
        <li><strong>{{ tr('ui.shell.permissions') }}</strong><span>{{ tr('ui.shell.role.and.feature.permissions.control.access.to') }}</span></li>
        <li><strong>{{ tr('ui.shell.operations.and.audit') }}</strong><span>{{ tr('ui.shell.review.job.executions.and.activity.logs') }}</span></li>
      </ul>

      <div class="hero-panel__footer">
        <div>
          <strong>{{ systemName || 'Peach Cloud' }}</strong>
          <span>{{ tr('auth.copyright') }}</span>
        </div>
        <div>
          <span>{{ tr('ui.shell.account.and.business.management') }}</span>
          <span>{{ tr('ui.shell.identity.and.collaboration') }}</span>
        </div>
      </div>

      <div class="hero-grid" />
      <div class="hero-glow hero-glow--top" />
      <div class="hero-glow hero-glow--bottom" />
    </aside>

    <main class="form-panel">
      <div class="form-wrap form-wrap--wide">
        <div v-if="languages.length > 1" class="auth-language">
          <select v-model="selectedLanguage" :aria-label="tr('ui.shell.language')">
            <option v-for="code in languages" :key="code" :value="code">{{ t('language.' + code, code) }}</option>
          </select>
        </div>
        <div class="mobile-brand">
          <PeachCloudLogo :compact="true" />
        </div>
        <slot />
      </div>
    </main>
  </div>
</template>

<style scoped>
.auth-language { display: flex; justify-content: flex-end; margin-bottom: 16px; }
.auth-language select { padding: 6px 10px; border: 1px solid #d9d9d9; border-radius: 6px; background: #fff; color: inherit; }
</style>
