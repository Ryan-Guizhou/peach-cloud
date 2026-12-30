<script setup lang="ts">
import { Modal as AModal } from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, nextTick, onBeforeUnmount, onMounted, ref, shallowRef } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import { initLogin, submitLogin } from '../../../api/auth'
import { brandConfig, loadBrandConfig } from '../../../composables/useBrandConfig'
import AuthShell from '../../../components/auth/AuthShell.vue'
import ClickWordCaptcha from '../../../components/auth/ClickWordCaptcha.vue'
import BlockPuzzleCaptcha from '../../../components/auth/BlockPuzzleCaptcha.vue'
import { syncDynamicRoutes } from '../../../router'
import { useAuthStore } from '../../../stores/auth'
import type { LoginInfo, LoginInitInfo } from '../../../types/auth'
import { encryptLoginPassword } from '../../../utils/rsa'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const accountKey = 'peach.login.account'
const loginUsername = ref('')
try { loginUsername.value = localStorage.getItem(accountKey) ?? '' }
catch { /* 禁用账号记忆时仍可手工输入。 */ }
const usernameInput = ref<HTMLInputElement>()
const passwordInput = ref<HTMLInputElement>()
const pendingLogin = shallowRef<LoginInfo>()
const sessionSaved = ref(false)
const locked = computed(() => isSubmitting.value || !!pendingLogin.value || challengeOpen.value)
let disposed = false
let initialization = 0
const loginPassword = ref('')
const showPassword = ref(false)
const remember = ref(!!loginUsername.value)
const challengeOpen = ref(false)
const isInitializing = ref(true)
const isSubmitting = ref(false)
const initInfo = ref<LoginInitInfo | null>(null)
const errorKey = ref('')
const serverError = ref('')
const formError = computed(() => serverError.value || (errorKey.value ? tr(errorKey.value) : ''))

function setError(key = '', error?: unknown) {
  errorKey.value = key
  serverError.value = error instanceof Error ? error.message : ''
}
const captchaVerification = ref('')
const captchaPassed = ref(false)

const captchaRequired = computed(() => initInfo.value?.captchaRequired !== false)
const captchaType = computed(() => initInfo.value?.captchaType ?? 'BLOCKPUZZLE')
const canSubmit = computed(() => {
  if (!initInfo.value || isInitializing.value || isSubmitting.value) {
    return false
  }
  return !challengeOpen.value
})

const initializeLogin = async (preserveError = false) => {
  const attempt = ++initialization
  initInfo.value = null
  isInitializing.value = true
  if (!preserveError) setError()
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
    if (!disposed && attempt === initialization) setError('ui.shell.sign.in.initialization.failed.try.again', error)
  } finally {
    if (attempt === initialization) isInitializing.value = false
  }
}

const onCaptchaVerified = (verification: string) => {
  if (!challengeOpen.value || disposed) return
  challengeOpen.value = false
  captchaVerification.value = verification
  captchaPassed.value = true
  setError()
  void handleSubmit()
}

const onCaptchaReset = () => {
  captchaVerification.value = ''
  captchaPassed.value = false
}

function forgetUnchecked(event: Event) {
  if (event.target instanceof HTMLInputElement && !event.target.checked) {
    try { localStorage.removeItem(accountKey) } catch { /* Storage may be disabled. */ }
  }
}

function saveAccount() {
  try {
    if (remember.value) localStorage.setItem(accountKey, loginUsername.value.trim())
    else localStorage.removeItem(accountKey)
  } catch { /* 保存偏好失败不影响已建立的会话。 */ }
}

async function enterWorkspace() {
  const info = pendingLogin.value
  if (!info || disposed) return
  if (!sessionSaved.value) {
    try {
      authStore.establishSession(info, false)
      sessionSaved.value = true
      saveAccount()
    } catch {
      setError('ui.login.session.failed')
      return
    }
  }
  try {
    syncDynamicRoutes()
    const target = route.query.redirect
    const preferred = info.defaultRoute
    const fallback = info.roleList?.length === 1 && preferred && router.getRoutes().some(item => item.path === preferred)
      ? preferred : '/workspace'
    const redirect = typeof target === 'string' && /^\/(?![\\/])/.test(target)
      && router.resolve(target).name !== 'not-found' ? target : fallback
    const failure = await router.replace(redirect)
    if (failure || router.currentRoute.value.name === 'login') setError('ui.login.navigation.failed')
  } catch {
    setError('ui.login.navigation.failed')
  }
}

async function handleSubmit() {
  if (!canSubmit.value || !initInfo.value || disposed) return
  if (!pendingLogin.value) {
    if (!loginUsername.value.trim() || !loginPassword.value) {
      setError('ui.shell.enter.your.account.and.password')
      const input = loginUsername.value.trim() ? passwordInput : usernameInput
      input.value?.focus()
      return
    }
    if (captchaRequired.value && !captchaPassed.value) {
      setError()
      challengeOpen.value = true
      return
    }
  }
  isSubmitting.value = true
  showPassword.value = false
  setError()
  try {
    if (!pendingLogin.value) {
      const password = await encryptLoginPassword(loginPassword.value, initInfo.value.publicKey)
      if (disposed) return
      const info = await submitLogin({
        username: loginUsername.value.trim(),
        password,
        captchaVerification: captchaRequired.value ? captchaVerification.value : undefined,
      })
      if (disposed) return
      pendingLogin.value = info
      loginPassword.value = ''
    }
    await enterWorkspace()
  } catch (error: unknown) {
    if (disposed) return
    loginPassword.value = ''
    setError('ui.shell.sign.in.failed.try.again.later', error)
    void initializeLogin(true)
  } finally {
    isSubmitting.value = false
    if (!disposed && !pendingLogin.value) {
      await nextTick()
      passwordInput.value?.focus()
    }
  }
}

function cancelChallenge() {
  challengeOpen.value = false
  onCaptchaReset()
  void nextTick(() => passwordInput.value?.focus())
}

function closeOnEscape(event: KeyboardEvent) {
  if (event.key !== 'Escape' || !challengeOpen.value) return
  event.stopPropagation()
  cancelChallenge()
}

onBeforeUnmount(() => {
  disposed = true
  initialization++
  pendingLogin.value = undefined
  window.removeEventListener('keydown', closeOnEscape, true)
})

onMounted(async () => {
  window.addEventListener('keydown', closeOnEscape, true)
  // 品牌配置与登录初始化并行加载，任一失败都不阻塞登录表单。
  void loadBrandConfig()
  await initializeLogin()
  if (disposed) return
  try {
    const reason = sessionStorage.getItem('peach.login.reason')
    sessionStorage.removeItem('peach.login.reason')
    if (reason && initInfo.value) setError(reason)
  } catch { /* 受限浏览器可能无法读取上次退出原因。 */ }
})
</script>

<template>
  <AuthShell
    :system-name="initInfo?.systemName"
    :system-description="initInfo?.systemDescription"
    :logo-url="brandConfig?.logoUrl"
    :logo-dark-url="brandConfig?.logoDarkUrl"
    :copyright-text="brandConfig?.copyrightText"
    :icp-license="brandConfig?.icpLicense"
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
            ref="usernameInput"
            v-model="loginUsername"
            type="text"
            autocomplete="username"
            :autofocus="!remember"
            :disabled="locked"
            :maxlength="100"
            :placeholder="tr('ui.shell.account.phone.or.email')"
          />
        </div>
      </label>

      <label class="field">
        <span>{{ tr('ui.shell.password') }}</span>
        <div class="field__control">
          <input
            ref="passwordInput"
            v-model="loginPassword"
            :type="showPassword ? 'text' : 'password'"
            :placeholder="'•'.repeat(8)"
            autocomplete="current-password"
            :autofocus="remember"
            :disabled="locked"
          />
          <button
            type="button"
            class="password-toggle"
            :disabled="locked"
            :aria-pressed="showPassword"
            :aria-label="showPassword ? tr('ui.shell.hide.password') : tr('ui.shell.show.password')"
            @click="showPassword = !showPassword"
          >
            {{ showPassword ? tr('ui.shell.hide') : tr('ui.shell.show') }}
          </button>
        </div>
      </label>

      <a-modal v-model:open="challengeOpen" :title="tr('ui.login.verify')" :width="380"
        :footer="null" centered destroy-on-close @cancel="cancelChallenge">
        <ClickWordCaptcha v-if="challengeOpen && captchaType === 'CLICKWORD'" @verified="onCaptchaVerified" />
        <BlockPuzzleCaptcha v-else-if="challengeOpen" :captcha-type="captchaType"
          @verified="onCaptchaVerified" @reset="onCaptchaReset" />
      </a-modal>

      <div class="form-row">
        <label class="remember-row">
          <input v-model="remember" type="checkbox" :disabled="locked" @change="forgetUnchecked" />
          <span>{{ tr('ui.login.remember') }}</span>
        </label>
        <RouterLink to="/forgot-password" class="forgot-link">{{ tr('ui.shell.forgot.password') }}</RouterLink>
      </div>

      <div v-if="formError" class="form-alert" role="alert">
        <span>{{ formError }}</span>
        <button v-if="!initInfo && !isInitializing" type="button" @click="initializeLogin()">{{ tr('ui.shell.retry.initialization') }}</button>
      </div>

      <button
        type="submit"
        class="primary-button"
        :disabled="!canSubmit"
        :aria-busy="isSubmitting"
      >
        <span v-if="isSubmitting" class="button-spinner" aria-hidden="true" />
        {{ pendingLogin ? tr('ui.login.continue') : isSubmitting ? tr('ui.shell.verifying.identity') : tr('ui.shell.sign.in.securely') }}
      </button>
    </form>
  </AuthShell>
</template>
