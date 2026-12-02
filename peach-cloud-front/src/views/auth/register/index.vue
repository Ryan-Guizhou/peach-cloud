<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AuthShell from '../../../components/auth/AuthShell.vue'
import IdentityVerificationForm from '../../../components/auth/IdentityVerificationForm.vue'
</script>

<template>
  <AuthShell>
    <div class="segment">
      <RouterLink to="/login" class="segment__item">登录</RouterLink>
      <RouterLink to="/register" class="segment__item is-active" aria-current="page">注册</RouterLink>
    </div>
    <header class="form-header">
      <h2>激活受邀账号</h2>
      <p>公共注册关闭。管理员邀请后，使用受邀账号和邀请邮箱验证码设置本人密码。</p>
    </header>
    <IdentityVerificationForm mode="ACTIVATE" />
    <p class="return-line"><RouterLink to="/login" class="forgot-link">返回登录</RouterLink></p>
  </AuthShell>
</template>
