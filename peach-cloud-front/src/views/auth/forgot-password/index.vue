<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AuthShell from '../../../components/auth/AuthShell.vue'
import IdentityVerificationForm from '../../../components/auth/IdentityVerificationForm.vue'
</script>

<template>
  <AuthShell>
    <div class="segment">
      <RouterLink to="/login" class="segment__item">登录</RouterLink>
      <RouterLink to="/register" class="segment__item">注册</RouterLink>
    </div>
    <header class="form-header">
      <h2>找回密码</h2>
      <p>使用本人已验证的邮箱恢复账号，成功后所有旧设备需要重新登录。</p>
    </header>
    <IdentityVerificationForm mode="RECOVER" />
    <p class="return-line"><RouterLink to="/login" class="forgot-link">返回登录</RouterLink></p>
  </AuthShell>
</template>
