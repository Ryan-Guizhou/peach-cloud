<script setup lang="ts">
import { tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'

import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { initLogin } from '../../../api/auth'
import { encryptLoginPassword } from '../../../utils/rsa'
import { useWebSocketStore } from '../../../stores/websocket'
import { clearDynamicRoutes } from '../../../router'
import { changeOwnPassword, fetchCurrentProfile, selectProfileAvatar, updateCurrentProfile, uploadProfileAvatar } from '../../../api/profile'
import AdminLayout from '../../../layouts/admin/index.vue'
import { useAuthStore } from '../../../stores/auth'
import type { AvatarHistoryItem, UserProfile, UserProfileUpdateRequest } from '../../../types/profile'


const MAX_FILE_SIZE = 5 * 1024 * 1024
const ALLOWED_TYPES = new Set(['image/jpeg', 'image/png'])
const LOADING_TIP_MS = 3000

const authStore = useAuthStore()
const router = useRouter()
const socket = useWebSocketStore()
const ownerToken = authStore.session?.token
let disposed = false
const isCurrent = () => !disposed && !!ownerToken && ownerToken === authStore.session?.token
const passwords = reactive({ current: '', next: '', repeat: '' })
const changingPassword = ref(false)
const passwordError = ref('')
async function changePassword() {
  if (!isCurrent() || changingPassword.value || isSaving.value || isUploading.value || selectingId.value) return
  passwordError.value = ''
  if (!passwords.next.trim() || passwords.next.length < 6 || passwords.next.length > 64) {
    passwordError.value = tr('ui.profile.password.rule')
    return
  }
  if (passwords.next !== passwords.repeat || passwords.current === passwords.next) {
    passwordError.value = tr(passwords.next !== passwords.repeat ? 'ui.profile.password.mismatch' : 'ui.profile.password.same')
    return
  }
  changingPassword.value = true
  try {
    const { publicKey } = await initLogin()
    if (!isCurrent()) return
    const [current, next] = await Promise.all([
      encryptLoginPassword(passwords.current, publicKey),
      encryptLoginPassword(passwords.next, publicKey),
    ])
    if (!isCurrent()) return
    await changeOwnPassword(current, next)
    if (!isCurrent()) return
    message.success(tr('ui.profile.password.changed'))
    socket.disconnect()
    authStore.clearSession()
    clearDynamicRoutes()
    await router.replace('/login')
  } catch (error: unknown) {
    passwordError.value = error instanceof Error ? error.message : tr('ui.profile.password.failed')
  } finally {
    passwords.current = passwords.next = passwords.repeat = ''
    changingPassword.value = false
  }
}
const fileInput = ref<HTMLInputElement | null>(null)
const profile = ref<UserProfile | null>(null)
const isLoading = ref(true)
const isLoadingSlow = ref(false)
const isUploading = ref(false)
const isSaving = ref(false)
const selectingId = ref('')
const errorMessage = ref('')
const successMessage = ref('')
let loadingTipTimer: ReturnType<typeof setTimeout> | null = null

const safeGet = <T, K extends keyof T>(obj: T | null | undefined, key: K, fallback: T[K]): T[K] => {
  if (obj === null || obj === undefined) return fallback
  const value = obj[key]
  return value === null || value === undefined ? fallback : value
}

const safeGetString = (obj: unknown, key: string, fallback = ''): string => {
  if (obj === null || obj === undefined) return fallback
  const o = obj as Record<string, unknown>
  const value = o[key]
  if (typeof value === 'string') return value
  if (typeof value === 'number') return String(value)
  return fallback
}

const safeGetNumber = (obj: unknown, key: string, fallback = 0): number => {
  if (obj === null || obj === undefined) return fallback
  const o = obj as Record<string, unknown>
  const value = o[key]
  if (typeof value === 'number') return value
  if (typeof value === 'string') {
    const parsed = Number(value)
    return Number.isFinite(parsed) ? parsed : fallback
  }
  return fallback
}

const normalizeAvatarHistoryItem = (raw: unknown): AvatarHistoryItem | null => {
  if (!raw || typeof raw !== 'object') return null
  const avatarHistoryId = safeGetString(raw, 'avatarHistoryId')
  if (!avatarHistoryId) return null
  return {
    avatarHistoryId,
    fileId: safeGetString(raw, 'fileId'),
    avatarUrl: safeGetString(raw, 'avatarUrl'),
    sortNo: safeGetNumber(raw, 'sortNo', 0),
    isCurrent: safeGetNumber(raw, 'isCurrent', 0),
    createdTime: safeGetString(raw, 'createdTime'),
  }
}

const normalizeUserProfile = (raw: unknown, fallback: UserProfile | null): UserProfile => {
  const obj = (raw && typeof raw === 'object') ? (raw as Record<string, unknown>) : null
  const session = authStore.session
  const historyRaw = obj && Array.isArray(obj.avatarHistory) ? obj.avatarHistory : []
  const avatarHistory: AvatarHistoryItem[] = []
  for (const item of historyRaw) {
    const normalized = normalizeAvatarHistoryItem(item)
    if (normalized) avatarHistory.push(normalized)
  }
  let currentAvatar: AvatarHistoryItem | undefined
  const currentRaw = obj?.currentAvatar
  if (currentRaw && typeof currentRaw === 'object') {
    currentAvatar = normalizeAvatarHistoryItem(currentRaw) ?? undefined
  }
  if (!currentAvatar) {
    currentAvatar = avatarHistory.find(a => a.isCurrent === 1)
  }
  return {
    userId: safeGetString(obj, 'userId') || fallback?.userId || session?.userId || 'unknown',
    userCode: safeGetString(obj, 'userCode') || fallback?.userCode || session?.userName || 'unknown',
    userName: safeGetString(obj, 'userName') || fallback?.userName || session?.userName || tr('ui.user.unknown.user'),
    mobilePhone: safeGetString(obj, 'mobilePhone') || fallback?.mobilePhone || undefined,
    email: safeGetString(obj, 'email') || fallback?.email || undefined,
    status: safeGetString(obj, 'status') || undefined,
    lastestLogin: safeGetString(obj, 'lastestLogin') || fallback?.lastestLogin || undefined,
    defaultOrgId: safeGetString(obj, 'defaultOrgId') || undefined,
    currentAvatar,
    avatarHistory,
  }
}

const buildFallbackProfile = (): UserProfile | null => {
  const session = authStore.session
  if (!session) return null
  return {
    userId: session.userId,
    userCode: session.userName,
    userName: session.userName,
    mobilePhone: undefined,
    email: undefined,
    status: tr('ui.file.active'),
    lastestLogin: undefined,
    defaultOrgId: session.orgId,
    currentAvatar: undefined,
    avatarHistory: [],
  }
}

const fallbackProfile = computed<UserProfile | null>(buildFallbackProfile)

const profileForm = reactive<UserProfileUpdateRequest>({
  userName: fallbackProfile.value?.userName || '',
  mobilePhone: fallbackProfile.value?.mobilePhone || '',
  email: fallbackProfile.value?.email || '',
})

const displayProfile = computed<UserProfile | null>(() => profile.value || fallbackProfile.value)

const initials = computed(() => {
  const name = displayProfile.value?.userName || authStore.session?.userName || 'U'
  return name.slice(0, 2).toUpperCase()
})

const clearLoadingTipTimer = () => {
  if (loadingTipTimer !== null) {
    clearTimeout(loadingTipTimer)
    loadingTipTimer = null
  }
}

const startLoadingTipTimer = () => {
  clearLoadingTipTimer()
  isLoadingSlow.value = false
  loadingTipTimer = setTimeout(() => {
    isLoadingSlow.value = true
  }, LOADING_TIP_MS)
}

const stopLoading = () => {
  clearLoadingTipTimer()
  isLoading.value = false
  isLoadingSlow.value = false
}

const applyProfileToForm = (p: UserProfile) => {
  profileForm.userName = safeGet(p, 'userName', '')
  profileForm.mobilePhone = safeGet(p, 'mobilePhone', '')
  profileForm.email = safeGet(p, 'email', '')
}

const loadProfile = async (preserveChanges = false): Promise<void> => {
  if (loadingTipTimer !== null) return
  isLoading.value = true
  errorMessage.value = ''
  successMessage.value = ''
  startLoadingTipTimer()

  try {
    const raw = await fetchCurrentProfile()
    if (!isCurrent()) return
    const normalized = normalizeUserProfile(raw, fallbackProfile.value)
    profile.value = normalized
    authStore.setAvatar(normalized.currentAvatar?.avatarUrl)
    if (!preserveChanges) applyProfileToForm(normalized)
  } catch (error: unknown) {
    const msg = error instanceof Error ? error.message : tr('ui.profile.could.not.load.profile')
    errorMessage.value = msg
    if (!profile.value && fallbackProfile.value) applyProfileToForm(fallbackProfile.value)
  } finally {
    stopLoading()
  }
}

const defaultOrgName = computed(() => {
  const id = profile.value?.defaultOrgId
  if (!id) return tr('ui.system.unset')
  return authStore.loginInfo?.userOrgList?.find(org => org.orgId === id)?.orgName
    || (id === authStore.session?.orgId && authStore.session?.orgName) || tr('ui.system.hidden.or.disabled')
})
const roleNames = computed(() => authStore.loginInfo?.roleList?.map(role => role.roleName || role.roleCode).join('、'))
const accountStatus = computed(() => {
  const status = profile.value?.status
  if (!status) return tr('ui.user.unknown')
  return ({ ENABLE: tr('common.enable'), DISABLE: tr('common.disable'), '1': tr('common.enable'), '0': tr('common.disable') } as Record<string, string>)[status] ?? status
})

const openFilePicker = () => fileInput.value?.click()

const nameInput = ref<HTMLInputElement>()
const emailInput = ref<HTMLInputElement>()
const invalidField = ref<'name' | 'email'>()
const handleSaveProfile = async () => {
  if (!isCurrent() || changingPassword.value || !profile.value || isSaving.value || isUploading.value || selectingId.value) return
  invalidField.value = undefined
  const userName = profileForm.userName.trim()
  const mobilePhone = profileForm.mobilePhone?.trim() ?? ''
  const email = profileForm.email?.trim() ?? ''
  errorMessage.value = ''
  successMessage.value = ''
  if (!userName) {
    invalidField.value = 'name'
    nameInput.value?.focus()
    return
  }
  if (emailInput.value && !emailInput.value.validity.valid) {
    invalidField.value = 'email'
    emailInput.value.focus()
    return
  }

  isSaving.value = true
  try {
    const raw = await updateCurrentProfile({ userName, mobilePhone, email })
    if (!isCurrent()) return
    const normalized = normalizeUserProfile(raw, fallbackProfile.value)
    profile.value = normalized
    applyProfileToForm(normalized)
    authStore.updateProfileName(normalized.userName)
    successMessage.value = tr('ui.user.profile.updated')
  } catch (error: unknown) {
    errorMessage.value = error instanceof Error ? error.message : tr('ui.profile.could.not.save.profile')
  } finally {
    isSaving.value = false
  }
}

const handleFileChange = async (event: Event) => {
  const target = event.target
  if (!isCurrent() || changingPassword.value || isSaving.value || isUploading.value || selectingId.value || !profile.value) return
  if (!(target instanceof HTMLInputElement) || !target.files?.length) {
    return
  }
  const file = target.files[0]
  target.value = ''
  errorMessage.value = ''
  successMessage.value = ''
  if (!ALLOWED_TYPES.has(file.type)) {
    errorMessage.value = tr('ui.user.only.jpg.and.png.images.are.supported')
    return
  }
  if (file.size > MAX_FILE_SIZE) {
    errorMessage.value = tr('ui.user.avatar.must.not.exceed.5.mb')
    return
  }

  isUploading.value = true
  try {
    const saved = await uploadProfileAvatar(file)
    if (!isCurrent()) return
    authStore.setAvatar(saved.avatarUrl)
    await loadProfile(true)
    if (!errorMessage.value) successMessage.value = tr('ui.user.new.avatar.uploaded.and.selected')
  } catch (error: unknown) {
    errorMessage.value = error instanceof Error ? error.message : tr('ui.profile.avatar.upload.failed')
  } finally {
    isUploading.value = false
  }
}

const handleSelectAvatar = async (avatarHistoryId: string) => {
  if (!isCurrent() || changingPassword.value || isSaving.value || isUploading.value || selectingId.value || !profile.value) return
  if (!avatarHistoryId) return
  selectingId.value = avatarHistoryId
  errorMessage.value = ''
  successMessage.value = ''
  try {
    const saved = await selectProfileAvatar(avatarHistoryId)
    if (!isCurrent()) return
    authStore.setAvatar(saved.avatarUrl)
    await loadProfile(true)
    if (!errorMessage.value) successMessage.value = tr('ui.user.avatar.restored.and.moved.to.the.top')
  } catch (error: unknown) {
    errorMessage.value = error instanceof Error ? error.message : tr('ui.profile.could.not.change.avatar')
  } finally {
    selectingId.value = ''
  }
}

onMounted(() => { void loadProfile() })

onBeforeUnmount(() => { disposed = true; clearLoadingTipTimer() })
</script>

<template>
  <AdminLayout responsive>
  <div class="profile-page">


    <div class="profile-content">
      <section class="profile-heading">
        <div>
          <span>{{ tr('ui.user.personal.profile') }}</span>
          <h1>{{ tr('ui.shell.profile') }}</h1>
          <p>{{ tr('ui.user.manage.your.profile.identity.and.avatar.history') }}</p>
        </div>
        <span class="profile-status"><i /> {{ profile ? tr('ui.user.profile.synced') : tr('ui.user.pending.sync') }}</span>
      </section>

      <!-- 加载中 -->
      <div v-if="isLoading" class="profile-state profile-state--loading" aria-live="polite">
        <div class="profile-spinner" aria-hidden="true" />
        <div class="profile-state__body">
          <strong>{{ tr('ui.user.syncing.profile') }}</strong>
          <small v-if="isLoadingSlow">{{ tr('ui.user.this.is.taking.longer.than.expected.check') }}</small>
        </div>
      </div>

      <!-- 加载完成 -->
      <template v-else>

        <div
          v-if="errorMessage"
          class="profile-feedback profile-feedback--block is-error"
          role="alert"
        >
          <div class="profile-feedback__main">
            <strong>{{ profile ? tr('ui.user.operation.incomplete') : tr('ui.profile.could.not.load.profile') }}</strong>
            <p>{{ errorMessage }}</p>
          </div>
          <button type="button" class="profile-retry-btn" @click="loadProfile()">{{ tr('ui.shell.reload') }}</button>
        </div>

        <!-- 中性提示：接口没出错，但 profile 没加载（可能是代码异常），这里显示 fallback 兜底 -->
        <div v-else-if="!profile && displayProfile" class="profile-feedback profile-feedback--block" role="status">
          <div class="profile-feedback__main">
            <strong>{{ tr('ui.user.local.session.loaded') }}</strong>
            <p>{{ tr('ui.user.only.basic.session.details.are.available.start') }}</p>
          </div>
          <button type="button" class="profile-retry-btn" @click="loadProfile()">{{ tr('ui.shell.reload') }}</button>
        </div>

        <!-- 成功提示 -->
        <div v-if="successMessage && !errorMessage" class="profile-feedback" role="status">
          {{ successMessage }}
        </div>

        <!-- 身份卡片 + 个人信息卡片（只要 displayProfile 就渲染，不管其它状态） -->
        <section class="profile-grid" v-if="displayProfile">
          <article class="profile-card profile-identity">
            <span class="profile-card__eyebrow">{{ tr('ui.user.current.identity') }}</span>
            <div class="profile-avatar profile-avatar--large">
              <img v-if="displayProfile.currentAvatar?.avatarUrl" :src="displayProfile.currentAvatar.avatarUrl" :alt="tr('ui.user.avatar.for.0', [displayProfile.userName])" />
              <strong v-else>{{ initials }}</strong>
              <span class="profile-avatar__live" aria-hidden="true" />
            </div>
            <h2>{{ displayProfile.userName }}</h2>
            <p>@{{ displayProfile.userCode }}</p>
            <div class="profile-context">
              <div><span>{{ tr('notice.org') }}</span><strong>{{ authStore.session?.orgName || tr('ui.user.organization.unavailable') }}</strong></div>
              <div><span>{{ tr('ui.user.current.role') }}</span><strong>{{ roleNames || tr('ui.user.no.role') }}</strong></div>
              <div><span>{{ tr('ui.user.last.sign.in') }}</span><strong>{{ profile?.lastestLogin || tr('ui.monitor.no.records') }}</strong></div>
            </div>
              <div class="profile-readonly-grid">
                <div>
                  <span>{{ tr('ui.user.user.id') }}</span>
                  <strong>{{ displayProfile.userId }}</strong>
                </div>
                <div>
                  <span>{{ tr('ui.system.sign.in.account') }}</span>
                  <strong>{{ displayProfile.userCode }}</strong>
                </div>
                <div>
                  <span>{{ tr('ui.user.account.status') }}</span>
                  <strong><em>{{ accountStatus }}</em></strong>
                </div>
                <div>
                  <span>{{ tr('ui.system.default.organization') }}</span>
                  <strong>{{ defaultOrgName }}</strong>
                </div>
              </div>
          </article>

          <div class="account-panels">
          <article class="profile-card profile-details">
            <header>
              <div>
                <span class="profile-card__eyebrow">{{ tr('profile.basic') }}</span>
                <h2>{{ tr('ui.user.personal.information') }}</h2>
              </div>
              <small>{{ tr('ui.user.editable') }}</small>
            </header>
            <form class="profile-form" novalidate @submit.prevent="handleSaveProfile">
              <label class="profile-field">
                <span>{{ tr('ui.system.user.name') }}</span>
                <input ref="nameInput" :disabled="!profile || isSaving || changingPassword" v-model="profileForm.userName" type="text" maxlength="50" required autocomplete="name"
                  :aria-invalid="invalidField === 'name'" :aria-describedby="invalidField === 'name' ? 'profile-name-error' : undefined"
                  @input="invalidField === 'name' && (invalidField = undefined)" />
                <small v-if="invalidField === 'name'" id="profile-name-error" role="alert">{{ tr('ui.user.user.name.is.required') }}</small>
              </label>
              <label class="profile-field">
                <span>{{ tr('ui.user.mobile.phone') }}</span>
                <input :disabled="!profile || isSaving || changingPassword" v-model="profileForm.mobilePhone" type="tel" maxlength="20" autocomplete="tel" :placeholder="tr('ui.system.unset')" />
              </label>
              <label class="profile-field">
                <span>{{ tr('ui.user.email.address') }}</span>
                <input ref="emailInput" :disabled="!profile || isSaving || changingPassword" v-model="profileForm.email" type="email" maxlength="100" autocomplete="email" :placeholder="tr('ui.system.unset')"
                  :aria-invalid="invalidField === 'email'" :aria-describedby="invalidField === 'email' ? 'profile-email-error' : undefined"
                  @input="invalidField === 'email' && (invalidField = undefined)" />
                <small v-if="invalidField === 'email'" id="profile-email-error" role="alert">{{ tr('ui.user.invalid.email') }}</small>
              </label>
              <button class="profile-save" type="submit" :disabled="changingPassword || !profile || isSaving || isUploading || Boolean(selectingId)">
                {{ isSaving ? tr('ui.user.saving') : tr('ui.user.save.profile') }}
              </button>
            </form>
          </article>
          <article v-if="profile" class="profile-card profile-details">
            <header><div>
              <h2>{{ tr('ui.profile.password.title') }}</h2>
              <p>{{ tr('ui.profile.password.notice') }}</p>
            </div></header>
            <form class="profile-form password-form" @submit.prevent="changePassword">
              <label class="profile-field">
                <span>{{ tr('ui.profile.password.current') }}</span>
                <input v-model="passwords.current" type="password" required autocomplete="current-password" :disabled="changingPassword" />
              </label>
              <label class="profile-field">
                <span>{{ tr('ui.profile.password.new') }}</span>
                <input v-model="passwords.next" type="password" required minlength="6" maxlength="64" autocomplete="new-password"
                  :placeholder="tr('ui.profile.password.rule')" :disabled="changingPassword" />
              </label>
              <label class="profile-field">
                <span>{{ tr('ui.profile.password.confirm') }}</span>
                <input v-model="passwords.repeat" type="password" required maxlength="64" autocomplete="new-password" :disabled="changingPassword" />
              </label>
              <p v-if="passwordError" role="alert">{{ passwordError }}</p>
              <button type="submit" class="profile-save" :disabled="changingPassword || isSaving || isUploading || Boolean(selectingId)">
                {{ changingPassword ? tr('ui.user.saving') : tr('ui.profile.password.title') }}
              </button>
            </form>
          </article>
          </div>
        </section>

        <!-- 头像管理卡片 -->
        <section class="profile-card avatar-manager" v-if="displayProfile">
          <header>
            <div>
              <span class="profile-card__eyebrow">{{ tr('profile.avatarHistory') }}</span>
              <h2>{{ tr('ui.user.manage.avatar') }}</h2>
              <p>{{ tr('ui.user.your.10.most.recent.avatars.are.saved') }}</p>
            </div>
            <div>
              <input ref="fileInput" class="visually-hidden" type="file" accept="image/jpeg,image/png" @change="handleFileChange" />
              <button class="profile-upload" type="button" :disabled="!profile || isUploading || isSaving || Boolean(selectingId)" @click="openFilePicker">
                {{ isUploading ? tr('ui.user.uploading') : tr('ui.user.upload.avatar') }}
              </button>
              <small>{{ tr('ui.user.jpg.png.max.5.mb') }}</small>
            </div>
          </header>

          <div v-if="!displayProfile.avatarHistory || displayProfile.avatarHistory.length === 0" class="avatar-empty">
            <p>{{ tr('ui.user.upload.your.first.avatar.to.start.your') }}</p>
            <small>{{ tr('ui.user.if.the.list.stays.empty.check.the') }}</small>
          </div>

          <div v-else class="avatar-history" :aria-label="tr('ui.user.previous.avatars')">
            <button
              v-for="avatar in displayProfile.avatarHistory"
              :key="avatar.avatarHistoryId"
              class="avatar-history__item"
              :class="{ 'is-current': avatar.isCurrent === 1 }"
              type="button"
              :disabled="isUploading || isSaving || avatar.isCurrent === 1 || Boolean(selectingId)"
              :aria-label="avatar.isCurrent === 1 ? tr('ui.user.current.avatar') : tr('ui.user.use.this.avatar')"
              @click="handleSelectAvatar(avatar.avatarHistoryId)"
            >
              <span class="avatar-history__image">
                <img v-if="avatar.avatarUrl" :src="avatar.avatarUrl" :alt="tr('ui.user.previous.avatars')" loading="lazy" />
                <strong v-else>{{ initials }}</strong>
              </span>
              <span>
                {{ avatar.isCurrent === 1 ? tr('ui.user.in.use') : selectingId === avatar.avatarHistoryId ? tr('ui.user.switching') : tr('ui.user.previous.0', [avatar.sortNo]) }}
              </span>
            </button>
          </div>
        </section>

        <!-- 完全没资料的兜底：引导返回登录页 -->
        <div v-if="!displayProfile" class="profile-state profile-state--error">
          <span>{{ tr('ui.user.profile.unavailable.return.to.sign.in.and') }}</span>
          <RouterLink class="profile-back profile-back--inline" to="/login">{{ tr('ui.shell.back.to.sign.in') }}</RouterLink>
        </div>
</template>
    </div>
  </div>
  </AdminLayout>
</template>

<style scoped>
.profile-page { min-height: 0; background: transparent; color: var(--color-text-primary); }
.profile-topbar { display: flex; align-items: center; justify-content: space-between; min-height: 82px; padding: 0 clamp(20px,5vw,72px); border-bottom: 1px solid var(--color-border); background: var(--color-bg-surface); backdrop-filter: blur(18px); }
.profile-back { display: inline-flex; align-items: center; min-height: 44px; padding: 0 15px; border: 1px solid var(--color-border); border-radius: var(--control-radius); color: var(--color-text-secondary); font-size: 12px; }
.profile-back--inline { margin-left: 12px; padding: 10px 14px; color: white; background: var(--color-accent-strong); border-color: transparent; }
.profile-content { width: min(1160px, calc(100% - 40px)); margin: 0 auto; padding: 46px 0 70px; }
.profile-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 24px; margin-bottom: 28px; }
.profile-heading > div > span,.profile-card__eyebrow { color: var(--color-accent); font-size: 12px; font-weight: 650; letter-spacing: .04em; }
.profile-heading h1 { margin: 9px 0 0; font-size: clamp(32px,4vw,48px); letter-spacing: -.05em; }.profile-heading p { margin: 9px 0 0; color: var(--color-text-muted); }
.profile-status { display: inline-flex; align-items: center; gap: 8px; color: var(--color-success); font-size: 11px; }.profile-status i { width: 7px; height: 7px; border-radius: 50%; background: currentColor; box-shadow: 0 0 12px currentColor; }
.profile-grid { display: grid; grid-template-columns: minmax(250px,.68fr) minmax(0,1.32fr); gap: 16px; margin-top: 16px; }.profile-card { border: 1px solid var(--color-border); border-radius: var(--card-radius); background: var(--color-bg-surface); box-shadow: var(--shadow-raised); }
.profile-identity { display: flex; align-items: center; flex-direction: column; padding: 30px; text-align: center; }.profile-avatar { position: relative; display: grid; overflow: hidden; place-items: center; border: 1px solid var(--color-border-strong); border-radius: 50%; background: var(--color-bg-soft); }.profile-avatar--large { width: 128px; height: 128px; margin: 24px 0 16px; }.profile-avatar img,.avatar-history__image img { width: 100%; height: 100%; object-fit: cover; }.profile-avatar strong { font-size: 32px; }.profile-avatar__live { position: absolute; right: 8px; bottom: 12px; width: 13px; height: 13px; border: 3px solid var(--color-bg-surface); border-radius: 50%; background: var(--color-success); }.profile-identity h2 { margin: 0; font-size: 24px; }.profile-identity > p { margin: 6px 0 22px; color: var(--color-text-muted); font-size: 12px; }
.profile-context { width: 100%; border-top: 1px solid var(--color-border); }.profile-context div { display: flex; justify-content: space-between; gap: 10px; padding: 13px 0; border-bottom: 1px solid var(--color-border); text-align: left; }.profile-context span,.profile-context strong { font-size: 11px; }.profile-context span { color: var(--color-text-muted); }.profile-context strong { overflow: hidden; max-width: 65%; text-overflow: ellipsis; white-space: nowrap; }
.profile-details { padding: 28px; }.profile-details header,.avatar-manager header { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }.profile-details h2,.avatar-manager h2 { margin: 7px 0 0; font-size: 19px; }.profile-details header small { color: var(--color-text-muted); }.profile-form { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-top: 24px; }.profile-field { display: flex; min-width: 0; flex-direction: column; gap: 8px; }.profile-field:first-child { grid-column: 1 / -1; }.profile-field span,.profile-readonly-grid span { color: var(--color-text-muted); font-size: 10px; }.profile-field input { width: 100%; min-height: 44px; padding: 0 13px; border: 1px solid var(--color-border); border-radius: var(--control-radius); outline: none; background: var(--color-bg-surface); color: var(--color-text-primary); }.profile-field input:focus { border-color: var(--color-border-strong); box-shadow: 0 0 0 3px var(--color-bg-soft); }.profile-field input::placeholder { color: var(--color-text-muted); }.profile-readonly-grid { display: grid; grid-column: 1 / -1; grid-template-columns: 1fr 1fr; gap: 1px; overflow: hidden; border: 1px solid var(--color-border); border-radius: var(--radius-sm); background: var(--color-border); }.profile-readonly-grid div { min-width: 0; padding: 13px; background: var(--color-bg-surface); }.profile-readonly-grid strong { display: block; overflow: hidden; margin-top: 7px; color: var(--color-text-secondary); font-size: 12px; font-style: normal; text-overflow: ellipsis; white-space: nowrap; }.profile-readonly-grid em { padding: 4px 8px; border-radius: 999px; background: rgba(37,216,179,.1); color: var(--color-success); font-style: normal; }.profile-save { justify-self: start; min-height: 44px; padding: 0 17px; border-radius: var(--control-radius); background: var(--color-accent); color: white; font-weight: 800; }
.avatar-manager { margin-top: 16px; padding: 28px; }.avatar-manager header p { max-width: 620px; margin: 8px 0 0; color: var(--color-text-muted); font-size: 12px; line-height: 1.6; }.avatar-manager header > div:last-child { display: flex; align-items: flex-end; flex-direction: column; gap: 7px; }.avatar-manager header small { color: var(--color-text-muted); font-size: 9px; }.profile-upload { min-height: 44px; padding: 0 17px; border-radius: var(--control-radius); background: var(--color-accent); color: white; font-weight: 800; }.profile-upload:focus-visible,.avatar-history__item:focus-visible,.profile-back:focus-visible,.profile-save:focus-visible { outline: 3px solid var(--color-border-strong); outline-offset: 3px; }
.avatar-history { display: grid; grid-template-columns: repeat(auto-fill,minmax(120px,1fr)); gap: 14px; margin-top: 26px; }.avatar-history__item { display: flex; align-items: center; flex-direction: column; gap: 9px; min-height: 144px; padding: 12px; border: 1px solid var(--color-border); border-radius: 13px; background: var(--color-bg-surface); color: var(--color-text-muted); font-size: 10px; }.avatar-history__item:not(:disabled):hover { border-color: var(--color-border-strong); transform: translateY(-2px); }.avatar-history__item.is-current { border-color: var(--color-border-strong); color: var(--color-accent); box-shadow: inset 0 0 28px var(--color-bg-soft); }.avatar-history__image { display: grid; overflow: hidden; width: 84px; height: 84px; place-items: center; border-radius: 50%; background: var(--color-bg-raised); }.avatar-empty,.profile-state { margin-top: 20px; padding: 28px; border: 1px dashed var(--color-border); border-radius: var(--card-radius); color: var(--color-text-muted); text-align: center; }.avatar-empty p { margin: 0 0 8px; color: var(--color-text-secondary); }.avatar-empty small { font-size: 10px; line-height: 1.6; opacity: .85; }.profile-state--loading { display: flex; align-items: center; gap: 18px; text-align: left; }.profile-state__body { flex: 1; min-width: 0; }.profile-state--loading strong { display: block; color: var(--color-text-secondary); font-size: 13px; }.profile-state--loading small { display: block; margin-top: 4px; color: var(--color-danger); font-size: 11px; line-height: 1.6; }.profile-state--error { display: flex; align-items: center; justify-content: center; gap: 12px; flex-wrap: wrap; }.profile-state__retry { min-height: 40px; padding: 0 14px; border-radius: 8px; color: white; background: var(--color-accent-strong); font-size: 12px; flex: none; }.profile-spinner { width: 38px; height: 38px; flex: none; border: 3px solid var(--color-border); border-top-color: var(--cyan-400); border-radius: 50%; animation: profile-spin 1s linear infinite; }.profile-feedback { margin-bottom: 16px; padding: 12px 15px; border: 1px solid rgba(37,216,179,.25); border-radius: 10px; background: rgba(37,216,179,.08); color: var(--color-success); font-size: 12px; }.profile-feedback.is-error { border-color: rgba(255,110,124,.25); background: rgba(255,110,124,.08); color: var(--color-danger); }.profile-feedback--block { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; padding: 18px 20px; margin-top: 0; margin-bottom: 16px; border-style: solid; }.profile-feedback--block .profile-feedback__main strong { display: block; margin-bottom: 6px; font-size: 13px; }.profile-feedback--block .profile-feedback__main p { margin: 0; color: inherit; line-height: 1.6; font-size: 12px; opacity: .92; }.profile-feedback--block.is-error .profile-feedback__main strong { color: var(--color-danger); }.profile-feedback__detail { margin: 10px 0 0; padding: 10px 12px; max-height: 160px; overflow: auto; border-radius: 8px; background: var(--color-bg-soft); color: var(--color-text-secondary); font-size: 10px; line-height: 1.6; white-space: pre-wrap; word-break: break-all; }.profile-retry-btn { min-height: 36px; padding: 0 14px; border-radius: 8px; color: white; background: var(--color-accent-strong); font-size: 12px; flex: none; }.visually-hidden { position: absolute; overflow: hidden; width: 1px; height: 1px; clip: rect(0,0,0,0); white-space: nowrap; }
@keyframes profile-spin { to { transform: rotate(360deg); } }
@media (max-width: 1040px) { .profile-grid { grid-template-columns: 1fr; }.avatar-history { grid-template-columns: repeat(3,1fr); }.profile-heading,.avatar-manager header,.profile-state--loading,.profile-feedback--block { flex-direction: column; }.avatar-manager header > div:last-child { align-items: flex-start; } }
@media (max-width: 520px) { .profile-content { width: min(100% - 24px,1160px); padding-top: 30px; }.profile-form,.profile-readonly-grid { grid-template-columns: 1fr; }.avatar-history { grid-template-columns: repeat(2,1fr); }.profile-topbar { min-height: 70px; padding: 0 12px; } }
@media (prefers-reduced-motion: reduce) { * { animation-duration: .01ms !important; animation-iteration-count: 1 !important; transition-duration: .01ms !important; } }

.profile-content { width: 100%; max-width: 1440px; padding: 0; }
.profile-heading h1 { font-size: 24px; }
.profile-field [role="alert"] { color: var(--color-danger); }
.profile-field input[aria-invalid="true"] { border-color: var(--color-danger); }
.profile-grid { align-items:start; grid-template-columns:minmax(240px, 30%) minmax(0, 1fr); gap:20px; }
.profile-identity .profile-readonly-grid { width:100%; margin-top:18px; grid-template-columns:minmax(0,1fr); text-align:left; }
.profile-form .profile-save { grid-column:1/-1; }
.account-panels { display:grid; min-width:0; gap:20px; }
.profile-details header p { color:var(--color-text-secondary); line-height:1.6; margin:6px 0 0; font-size:13px; }
.profile-form .profile-field { min-width:0; }
.profile-form input { width:100%; }
.profile-form .profile-field:first-child,.password-form [role=alert] { grid-column:1/-1; }
.password-form [role=alert] { margin:0; color:var(--color-danger,#b42318); }
.profile-readonly-grid strong,.profile-context strong { overflow-wrap:anywhere; }
@media (max-width:960px) { .profile-grid { grid-template-columns:1fr; } }
@media (max-width:540px) { .profile-details,.avatar-manager { padding:18px; } .profile-heading { flex-wrap:wrap; } }
</style>
