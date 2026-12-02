<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { initLogin } from '../../api/auth'
import { fetchSecurityStatus, requestIdentityChallenge, verifyIdentityChallenge, type SecurityStatus } from '../../api/account-security'
import { encryptLoginPassword } from '../../utils/rsa'
import type { LoginInitInfo } from '../../types/auth'
import { useAuthStore } from '../../stores/auth'
import { clearDynamicRoutes } from '../../router'
import BlockPuzzleCaptcha from './BlockPuzzleCaptcha.vue'

const router = useRouter()
const auth = useAuthStore()
const init = ref<LoginInitInfo | null>(null)
const status = ref<SecurityStatus | null>(null)
const form = reactive({ loginType: 'EMAIL' as 'EMAIL' | 'MOBILE_PHONE', contact: '', password: '', code: '', enableLogin: true })
const captcha = ref('')
const captchaKey = ref(0)
const challengeId = ref('')
const busy = ref(false)
const error = ref('')
const notice = ref('')

onMounted(async () => {
  try { [init.value, status.value] = await Promise.all([initLogin(), fetchSecurityStatus()]) }
  catch (failure) { error.value = failure instanceof Error ? failure.message : '加载安全设置失败' }
})

async function send() {
  if (!init.value || busy.value) return
  error.value = ''
  if (!form.contact || !form.password) { error.value = '请输入新联系方式和本人当前密码'; return }
  if (init.value.captchaRequired !== false && !captcha.value) { error.value = '请先完成滑块验证'; return }
  busy.value = true
  try {
    const result = await requestIdentityChallenge('CONTACT', {
      loginType: form.loginType, contact: form.contact, password: await encryptLoginPassword(form.password, init.value.publicKey),
      enableLogin: form.enableLogin, captchaVerification: captcha.value,
    })
    challengeId.value = result.challengeId
    form.password = ''
    notice.value = '验证码已提交投递，请在五分钟内输入。提交成功后所有旧设备需要重新登录。'
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '验证码发送失败' }
  finally { busy.value = false; captcha.value = ''; captchaKey.value += 1 }
}

async function verify() {
  if (busy.value || !challengeId.value) return
  error.value = ''
  if (!/^\d{6}$/.test(form.code)) { error.value = '请输入六位验证码'; return }
  busy.value = true
  try {
    await verifyIdentityChallenge('CONTACT', { challengeId: challengeId.value, code: form.code })
    form.code = ''; form.contact = ''; challengeId.value = ''
    auth.clearSession(); clearDynamicRoutes()
    await router.replace('/login')
  } catch (failure) { error.value = failure instanceof Error ? failure.message : '验证失败' }
  finally { busy.value = false }
}
</script>

<template>
  <section aria-label="本人联系方式验证">
    <h3>安全联系方式</h3>
    <p v-if="status">邮箱：{{ status.emailVerified ? '已验证' : '未验证' }} · 手机：{{ status.mobileVerified ? '已验证' : '未验证' }}</p>
    <p>此处维护全局账号；企业工作联系方式由企业成员管理单独维护。</p>
    <a-alert v-if="error" type="error" show-icon :message="error" role="alert" />
    <a-alert v-if="notice" type="info" show-icon :message="notice" role="status" />
    <a-form layout="vertical" :model="form" @finish="verify">
      <a-form-item label="联系方式类型"><a-select v-model:value="form.loginType" :disabled="busy || Boolean(challengeId)"><a-select-option value="EMAIL">邮箱</a-select-option><a-select-option value="MOBILE_PHONE">手机号</a-select-option></a-select></a-form-item>
      <a-form-item label="新的联系方式"><a-input v-model:value="form.contact" :maxlength="254" :disabled="busy || Boolean(challengeId)" /></a-form-item>
      <a-form-item label="验证后启用该联系方式登录"><a-switch v-model:checked="form.enableLogin" :disabled="busy || Boolean(challengeId)" /></a-form-item>
      <template v-if="!challengeId">
        <a-form-item label="本人当前密码"><a-input-password v-model:value="form.password" autocomplete="current-password" :disabled="busy" /></a-form-item>
        <BlockPuzzleCaptcha v-if="init && init.captchaRequired !== false" :key="captchaKey" :captcha-type="init.captchaType || 'BLOCKPUZZLE'" :disabled="busy" @verified="captcha = $event" @reset="captcha = ''" />
        <a-button :loading="busy" :disabled="!init" @click="send">发送验证码</a-button>
      </template>
      <template v-else>
        <a-form-item label="六位验证码"><a-input v-model:value="form.code" autocomplete="one-time-code" inputmode="numeric" :maxlength="6" :disabled="busy" /></a-form-item>
        <a-button type="primary" html-type="submit" :loading="busy">验证并保存</a-button>
        <a-button :disabled="busy" @click="challengeId = ''; form.code = ''">重新发送</a-button>
      </template>
    </a-form>
  </section>
</template>
