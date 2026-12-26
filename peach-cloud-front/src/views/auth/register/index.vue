<script setup lang="ts">
import { Alert as AAlert } from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { RouterLink } from 'vue-router'
import AuthShell from '../../../components/auth/AuthShell.vue'
</script>

<template>
  <AuthShell>
    <div class="segment">
      <RouterLink to="/login" class="segment__item">{{ tr('ui.shell.sign.in') }}</RouterLink>
      <RouterLink to="/register" class="segment__item is-active" aria-current="page">{{ tr('ui.shell.register') }}</RouterLink>
    </div>
    <header class="form-header">
      <h2>{{ tr('ui.shell.create.account') }}</h2>
      <p>{{ tr('ui.shell.contact.an.administrator.to.create.your.account') }}</p>
    </header>
    <a-alert type="info" show-icon :message="tr('ui.shell.self.service.registration.is.unavailable')" :description="tr('ui.shell.already.have.an.account.return.to.sign')" />
    <p class="return-line"><RouterLink to="/login" class="forgot-link">{{ tr('ui.shell.back.to.sign.in') }}</RouterLink></p>
  </AuthShell>
</template>
