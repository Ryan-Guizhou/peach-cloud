<script setup lang="ts">
import { computed } from 'vue'
import { tr } from '../../../composables/translations'

import FileUploadButton from '../../../components/admin/FileUploadButton.vue'
import CrudPage from '../../../components/admin/CrudPage.vue'

const fileStatuses = computed(() => ([
  { value: 'UPLOAD_PENDING', label: tr('ui.file.pending.upload') },
  { value: 'ACTIVE', label: tr('ui.file.active') },
  { value: 'DELETED', label: tr('ui.scheduler.deleted') },
  { value: 'UPLOAD_FAILED', label: tr('ui.file.upload.failed') },
]))
function businessType(value: unknown) {
  if (value === 'USER_AVATAR') return tr('ui.file.avatar')
  if (value === 'MANUAL_UPLOAD') return tr('ui.file.manual')
  return String(value || '—')
}
</script>

<template>
  <CrudPage
    :title="tr('ui.file.file.records')"
    :description="tr('ui.file.check.file.status.ownership.and.storage.location')"
    row-key="fileId"
    permission-prefix="fileRecord"
    :endpoint="{ pageList: '/file/internal/pageList' }"
    numbered
    :filters="[
      { label: tr('ui.file.file.or.display.name'), name: 'keyword' },
      { label: tr('ui.file.business.type'), name: 'bizType' },
      { label: tr('ui.file.business.id'), name: 'bizId' },
      { label: tr('ui.file.file.status'), name: 'fileStatus', type: 'select', options: fileStatuses },
    ]"
    :columns="[
      { title: tr('ui.file.file.name'), dataIndex: 'fileName' },
      { title: tr('ui.file.display.name'), dataIndex: 'displayName' },
      { title: tr('ui.file.business.type'), dataIndex: 'bizType', format: businessType },
      { title: tr('ui.file.business.id'), dataIndex: 'bizId' },
      { title: tr('ui.file.bucket'), dataIndex: 'bucketName' },
      { title: tr('ui.file.file.status'), dataIndex: 'fileStatus' },
      { title: tr('ui.file.created'), dataIndex: 'createdTime' },
    ]"
    :fields="[]"
  >
    <template #toolbar="{ reload }"><FileUploadButton @uploaded="reload" /></template>
  </CrudPage>
</template>
