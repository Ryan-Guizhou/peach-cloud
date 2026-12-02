<script setup lang="ts">
import { onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { initLogin } from '../../api/auth'
import { requestIdentityChallenge, verifyIdentityChallenge } from '../../api/account-security'
import type { LoginInitInfo } from '../../types/auth'
import { encryptLoginPassword } from '../../utils/rsa'
import BlockPuzzleCaptcha from './BlockPuzzleCaptcha.vue'

const props = defineProps<{ mode: 'ACTIVATE' | 'RECOVER' }>()
const init = ref<LoginInitInfo | null>(null)
const form = reactive({ username: '', code: '', password: '', confirmation: '', loginType: 'USER_CODE' as 'USER_CODE' | 'EMAIL' | 'MOBILE_PHONE' })
const challengeId = ref('')
const captcha = ref('')
const captchaKey = ref(0)
const busy = ref(false)
const error = ref('')
const notice = ref('')
const remaining = ref(0)
let timer: ReturnType<typeof setInterval> | undefined

async function initialize() {
  try { init.value = await initLogin() }
  catch (failure) { error.value = failure instanceof Error ? failure.message : '加载失败，请重试' }
}

async function send() {
  if (!init.value || busy.value || remaining.value > 0) return
  error.value = ''
  notice.value = ''
  if (!form.username.trim()) { error.value = '请输入受邀账号或已验证登录标识'; return }
  if (init.value.captchaRequired !== false && !captcha.value) { error.value = '请完成滑块验证'; return }
  busy.value = true
  try {
    const result = await requestIdentityChallenge(props.mode, {
      username: form.username.trim(), loginType: form.loginType, captchaVerification: captcha.value,
    })
    challengeId.value = result.challengeId
    notice.value = '如账号符合条件，验证码将发送至该账号的邮箱。请在五分钟内完成验证。'
    remaining.value = 60
    timer = setInterval(() => { remaining.value -= 1; if (remaining.value <= 0) clearInterval(timer) }, 1000)
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '发送失败' }
  finally { busy.value = false; captcha.value = ''; captchaKey.value += 1 }
}

async function submit() {
  if (!init.value || busy.value) return
  error.value = ''
  if (!challengeId.value || !/^\d{6}$/.test(form.code)) { error.value = '请先发送并输入六位验证码'; return }
  if (form.password.length < 12 || form.password !== form.confirmation) { error.value = '两次密码须一致，且至少12个字符'; return }
  busy.value = true
  try {
    await verifyIdentityChallenge(props.mode, { challengeId: challengeId.value, code: form.code,
      newPassword: await encryptLoginPassword(form.password, init.value.publicKey) })
    notice.value = '操作成功，请返回登录；受邀成员登录后还需本人确认加入企业。'
    challengeId.value = ''; form.password = ''; form.confirmation = ''; form.code = ''
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '验证失败' }
  finally { busy.value = false }
}

onMounted(initialize)
onBeforeUnmount(() => clearInterval(timer))
</script>

<template>
  <a-alert v-if="error" type="error" show-icon :message="error" role="alert" />
  <a-alert v-if="notice" type="info" show-icon :message="notice" role="status" />
  <a-form layout="vertical" :model="form" @finish="submit">
    <a-form-item v-if="mode === 'RECOVER'" label="登录标识类型">
      <a-select v-model:value="form.loginType" :disabled="busy || Boolean(challengeId)">
        <a-select-option value="USER_CODE">账号</a-select-option>
        <a-select-option value="EMAIL">已验证并启用登录的邮箱</a-select-option>
        <a-select-option value="MOBILE_PHONE">已验证并启用登录的手机号</a-select-option>
      </a-select>
    </a-form-item>
    <a-form-item label="账号或登录标识"><a-input v-model:value="form.username" autocomplete="username" :maxlength="254" :disabled="busy || Boolean(challengeId)" /></a-form-item>
    <BlockPuzzleCaptcha v-if="init && init.captchaRequired !== false" :key="captchaKey" :captcha-type="init.captchaType || 'BLOCKPUZZLE'" :disabled="busy" @verified="captcha = $event" @reset="captcha = ''" />
    <a-button :loading="busy" :disabled="!init || remaining > 0" @click="send">{{ remaining > 0 ? `${remaining}秒后重发` : '发送验证码' }}</a-button>
    <a-form-item label="六位邮箱验证码"><a-input v-model:value="form.code" autocomplete="one-time-code" inputmode="numeric" :maxlength="6" :disabled="busy" /></a-form-item>
    <a-form-item label="新密码"><a-input-password v-model:value="form.password" autocomplete="new-password" :disabled="busy" /></a-form-item>
    <a-form-item label="确认新密码"><a-input-password v-model:value="form.confirmation" autocomplete="new-password" :disabled="busy" /></a-form-item>
    <a-button type="primary" html-type="submit" :loading="busy" :disabled="!challengeId">验证并设置密码</a-button>
    <a-button v-if="challengeId" @click="challengeId = ''; form.code = ''">更换账号</a-button>
  </a-form>
  <p><RouterLink to="/login">返回登录</RouterLink></p>
</template>
