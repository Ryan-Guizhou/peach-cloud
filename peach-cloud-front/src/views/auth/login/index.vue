<script setup lang="ts">
import { Modal as AModal } from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import { initLogin, submitLogin } from '../../../api/auth'
import AuthShell from '../../../components/auth/AuthShell.vue'
import ClickWordCaptcha from '../../../components/auth/ClickWordCaptcha.vue'
import BlockPuzzleCaptcha from '../../../components/auth/BlockPuzzleCaptcha.vue'
import { syncDynamicRoutes } from '../../../router'
import { useAuthStore } from '../../../stores/auth'
import type { LoginInitInfo } from '../../../types/auth'
import { encryptLoginPassword } from '../../../utils/rsa'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const accountKey = 'peach.login.account'
const loginUsername = ref(localStorage.getItem(accountKey) ?? '')
let disposed = false
let initialization = 0
const loginPassword = ref('')
const isEmailFocused = ref(false)
const showPassword = ref(false)
const remember = ref(!!loginUsername.value)
const challengeOpen = ref(false)
const isInitializing = ref(true)
const isSubmitting = ref(false)
const initInfo = ref<LoginInitInfo | null>(null)
const formError = ref('')
const captchaVerification = ref('')
const captchaPassed = ref(false)

const passwordLength = computed(() => loginPassword.value.length)
const captchaRequired = computed(() => initInfo.value?.captchaRequired !== false)
const captchaType = computed(() => initInfo.value?.captchaType ?? 'BLOCKPUZZLE')
const canSubmit = computed(() => {
  if (!initInfo.value || isInitializing.value || isSubmitting.value) {
    return false
  }
  return !challengeOpen.value
})

const initializeLogin = async () => {
  const attempt = ++initialization
  initInfo.value = null
  isInitializing.value = true
  formError.value = ''
  captchaVerification.value = ''
  captchaPassed.value = false
  try {
    const result = await initLogin()
    if (attempt !== initialization || disposed) return
    initInfo.value = result
    if (initInfo.value.captchaRequired === false) {
      captchaPassed.value = true
    }
  } catch (error: unknown) {
    if (attempt === initialization) formError.value = error instanceof Error ? error.message : tr('ui.shell.sign.in.initialization.failed.try.again')
  } finally {
    if (attempt === initialization) isInitializing.value = false
  }
}

const onCaptchaVerified = (verification: string) => {
  if (!challengeOpen.value || disposed) return
  challengeOpen.value = false
  captchaVerification.value = verification
  captchaPassed.value = true
  formError.value = ''
  void handleSubmit()
}

const onCaptchaReset = () => {
  captchaVerification.value = ''
  captchaPassed.value = false
}

const handleSubmit = async () => {
  if (!canSubmit.value || disposed) return
  if (!initInfo.value) {
    formError.value = tr('ui.shell.initialize.sign.in.before.continuing')
    return
  }
  if (!loginUsername.value.trim() || !loginPassword.value) {
    formError.value = tr('ui.shell.enter.your.account.and.password')
    return
  }
  if (captchaRequired.value && !captchaPassed.value) {
    formError.value = ''
    challengeOpen.value = true
    return
  }

  isSubmitting.value = true
  formError.value = ''
  try {
    const encryptedPassword = await encryptLoginPassword(loginPassword.value, initInfo.value.publicKey)
    const loginInfo = await submitLogin({
      username: loginUsername.value.trim(),
      password: encryptedPassword,
      captchaVerification: captchaRequired.value ? captchaVerification.value : undefined,
    })
    if (disposed) return
    if (remember.value) localStorage.setItem(accountKey, loginUsername.value.trim())
    else localStorage.removeItem(accountKey)
    authStore.establishSession(loginInfo, false)
    syncDynamicRoutes()
    const redirect = typeof route.query.redirect === 'string'
      && route.query.redirect.startsWith('/')
      && !route.query.redirect.startsWith('//')
      ? route.query.redirect
      : ((loginInfo.roleList?.length ?? 0) === 1 && loginInfo.defaultRoute && router.getRoutes().some(item => item.path === loginInfo.defaultRoute) ? loginInfo.defaultRoute : '/workspace')
    await router.replace(redirect)
  } catch (error: unknown) {
    formError.value = error instanceof Error ? error.message : tr('ui.shell.sign.in.failed.try.again.later')
    const reason = formError.value
    await initializeLogin()
    if (initInfo.value) formError.value = reason
  } finally {
    isSubmitting.value = false
    loginPassword.value = ''
  }
}

function closeOnEscape(event: KeyboardEvent) {
  if (event.key !== 'Escape' || !challengeOpen.value) return
  event.stopPropagation()
  challengeOpen.value = false
  void initializeLogin()
}

onBeforeUnmount(() => {
  disposed = true
  window.removeEventListener('keydown', closeOnEscape, true)
})

onMounted(async () => {
  window.addEventListener('keydown', closeOnEscape, true)
  await initializeLogin()
  const reason = sessionStorage.getItem('peach.login.reason')
  sessionStorage.removeItem('peach.login.reason')
  if (reason && initInfo.value) formError.value = tr(reason)
})
</script>

<template>
  <AuthShell
    :system-name="initInfo?.systemName"
    :system-description="initInfo?.systemDescription"
    :is-typing="isEmailFocused"
    :show-password="showPassword"
    :password-length="passwordLength"
  >
    <header class="form-header form-header--left">
      <div class="system-status" :class="{ 'system-status--error': formError && !initInfo }">
        <span class="system-status__dot" />
        {{ isInitializing ? tr('ui.shell.establishing.a.secure.session') : initInfo ? tr('ui.shell.secure.session.ready') : tr('ui.shell.initialization.failed') }}
      </div>
      <h2>{{ tr('ui.shell.open.your.workspace') }}</h2>
      <p>{{ tr('ui.shell.your.organization.determines.which.data.menus.and') }}</p>
    </header>

    <form class="login-form" novalidate @submit.prevent="handleSubmit">
      <label class="field">
        <span>{{ tr('ui.shell.account') }}</span>
        <div class="field__control">
          <input
            v-model="loginUsername"
            type="text"
            autocomplete="username"
            autofocus
            :disabled="isSubmitting"
            :maxlength="100"
            :placeholder="tr('ui.shell.account.phone.or.email')"
            @focus="isEmailFocused = true"
            @blur="isEmailFocused = false"
          />
        </div>
      </label>

      <label class="field">
        <span>{{ tr('ui.shell.password') }}</span>
        <div class="field__control">
          <input
            v-model="loginPassword"
            :type="showPassword ? 'text' : 'password'"
            :placeholder="'•'.repeat(8)"
            autocomplete="current-password"
            :disabled="isInitializing || isSubmitting"
          />
          <button
            type="button"
            class="password-toggle"
            :aria-label="showPassword ? tr('ui.shell.hide.password') : tr('ui.shell.show.password')"
            @click="showPassword = !showPassword"
          >
            {{ showPassword ? tr('ui.shell.hide') : tr('ui.shell.show') }}
          </button>
        </div>
      </label>

      <a-modal v-model:open="challengeOpen" :title="tr('ui.login.verify')" :width="380"
        :footer="null" centered destroy-on-close @cancel="initializeLogin">
        <ClickWordCaptcha v-if="challengeOpen && captchaType === 'CLICKWORD'" @verified="onCaptchaVerified" />
        <BlockPuzzleCaptcha v-else-if="challengeOpen" :captcha-type="captchaType"
          @verified="onCaptchaVerified" @reset="onCaptchaReset" />
      </a-modal>

      <div class="form-row">
        <label class="remember-row">
          <button
            type="button"
            role="checkbox"
            :aria-checked="remember"
            :class="`remember-checkbox${remember ? ' is-checked' : ''}`"
            @click="remember = !remember"
          >
            <span v-if="remember" class="remember-indicator" />
          </button>
          <span>{{ tr('ui.login.remember') }}</span>
        </label>
        <RouterLink to="/forgot-password" class="forgot-link">{{ tr('ui.shell.forgot.password') }}</RouterLink>
      </div>

      <div v-if="formError" class="form-alert" role="alert">
        <span>{{ formError }}</span>
        <button v-if="!initInfo" type="button" @click="initializeLogin">{{ tr('ui.shell.retry.initialization') }}</button>
      </div>

      <button
        type="submit"
        class="primary-button"
        :disabled="!canSubmit"
        :aria-busy="isSubmitting"
      >
        <span v-if="isSubmitting" class="button-spinner" aria-hidden="true" />
        {{ isSubmitting ? tr('ui.shell.verifying.identity') : tr('ui.shell.sign.in.securely') }}
      </button>
    </form>
  </AuthShell>
</template>
