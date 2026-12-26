<script setup lang="ts">
import { Button as AButton, Result as AResult } from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="not-found-page">
    <a-result status="404" :title="tr('ui.error.page.not.found')" :sub-title="tr('ui.error.this.route.is.missing.from.the.local')">
      <template #extra>
        <a-button type="primary" @click="router.replace('/workspace')">{{ tr('ui.error.back.to.workspace') }}</a-button>
      </template>
    </a-result>
  </div>
</template>
