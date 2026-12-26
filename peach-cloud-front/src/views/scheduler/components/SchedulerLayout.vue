<script setup lang="ts">
import AdminLayout from '../../../layouts/admin/index.vue'
</script>

<template>
  <AdminLayout class="scheduler-layout"><slot /></AdminLayout>
</template>

<style scoped>
@media (max-width: 768px) {
  .scheduler-layout :deep(.ant-card-head-wrapper) { flex-wrap: wrap; gap: var(--space-2); }
  .scheduler-layout :deep(.ant-card-head-title) { white-space: normal; }
}
</style>
