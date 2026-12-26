<script setup lang="ts">
import { computed } from 'vue'
import { tr } from '../../../composables/translations'

import type { DataRecord } from '../../../api/admin'
import CrudPage from '../../../components/admin/CrudPage.vue'

const modules = computed(() => ([
  { value: 'USERSERVICE', label: tr('ui.log.user.service') },
  { value: 'FILESERVICE', label: tr('ui.log.file.service') },
  { value: 'MONIORSERVICE', label: tr('ui.log.monitoring.service') },
  { value: 'SCHEDULESERVICE', label: tr('ui.shell.scheduling') },
  { value: 'SYSCONFIG', label: tr('ui.log.system.configuration') },
  { value: 'SETTING', label: tr('ui.shell.system.settings') },
  { value: 'GENERATOR', label: tr('ui.log.code.generation') },
  { value: 'UNKNOWN', label: tr('ui.log.unknown.module') },
]))
const operations = computed(() => ([
  { value: 'SELECT', label: tr('ui.shell.search') },
  { value: 'INSERT', label: tr('common.create') },
  { value: 'UPDATE', label: tr('ui.log.update') },
  { value: 'DELETE', label: tr('ui.shell.delete') },
  { value: 'UNKNOWN', label: tr('ui.log.unknown.operation') },
]))
const results = computed(() => ([{ value: 'Y', label: tr('ui.scheduler.success') }, { value: 'N', label: tr('ui.scheduler.failed') }]))
const reasons = computed(() => (new Map([
  ['UPLOAD_REJECTED', tr('ui.log.upload.rejected')],
  ['STORAGE_REJECTED', tr('ui.log.storage.rejected')],
  ['FAIL', tr('ui.log.internal.server.error')],
  ['BUSINESS_FAIL_CODE', tr('ui.log.business.operation.failed')],
  ['NOT_FOUND', tr('ui.log.requested.resource.not.found')],
  ['UNAUTHORIZED', tr('ui.log.unauthorized')],
  ['FORBIDDEN', tr('ui.log.access.denied')],
  ['NOT_SUPPORTED', tr('ui.log.unsupported.operation')],
  ['REQUEST_TIMEOUT', tr('ui.log.request.timed.out')],
  ['STATUS_BIZ_NEED_CONFIRM', tr('ui.log.confirmation.required')],
  ['GONE', tr('ui.log.resource.deleted')],
  ['LENGTH_REQUIRED', tr('ui.log.request.length.required')],
  ['PRECONDITION_FAILED', tr('ui.log.preconditions.not.met')],
  ['UNSUPPORTED_MEDIA_TYPE', tr('ui.log.unsupported.media.type')],
  ['API_REQ_LOCK_GET_ERROR', tr('ui.log.too.many.fetch.requests')],
  ['API_REQ_LOCK_VERIFY_ERROR', tr('ui.log.too.many.verification.requests')],
  ['API_REQ_LOCK_CHECK_ERROR', tr('ui.log.too.many.check.requests')],
  ['API_REQ_PARAM_ERROR', tr('ui.log.api.parameter.validation.failed')],
  ['PARAM_ERROR', tr('ui.log.invalid.request.parameters')],
  ['API_CAPTCHA_INVALID', tr('ui.log.verification.code.expired')],
  ['TOO_MANY_REQUESTS', tr('ui.log.too.many.requests')],
  ['Business processing failed', tr('ui.log.business.operation.failed.no.specific.reason.was')],
  ['BusinessException', tr('ui.log.business.exception')],
  ['IllegalArgumentException', tr('ui.log.invalid.argument')],
  ['MethodArgumentNotValidException', tr('ui.log.request.parameter.validation.failed')],
  ['ConstraintViolationException', tr('ui.log.constraint.validation.failed')],
  ['AccessDeniedException', tr('ui.log.permission.denied')],
  ['DuplicateKeyException', tr('ui.log.duplicate.record')],
  ['SocketTimeoutException', tr('ui.log.network.timeout')],
  ['TimeoutException', tr('ui.log.operation.timed.out')],
  ['NullPointerException', tr('ui.log.unexpected.null.value')],
])))

function failureReason(value: unknown, record: DataRecord) {
  if (record.isSuccess !== 'N') return '—'
  const reason = String(value ?? '').trim()
  if (!reason) return tr('ui.log.failure.reason.unavailable')
  const label = reasons.value.get(reason)
  if (label) return label
  return /^[A-Za-z]+(?:Exception|Error)$/.test(reason)
    ? tr('ui.log.service.error.0', [reason])
    : tr('ui.log.business.operation.failed.no.public.reason.available')
}
</script>

<template>
  <CrudPage
    :title="tr('ui.shell.operation.logs')"
    :description="tr('ui.log.filter.by.module.operation.and.result.enter')"
    row-key="id"
    permission-prefix="operationLog"
    :endpoint="{ pageList: '/auth/operLog/pageList' }"
    numbered
    :filters="[
      { label: tr('ui.log.module'), name: 'moduleCode', type: 'select', options: modules },
      { label: tr('ui.log.operation.type'), name: 'optTypeCode', type: 'select', options: operations },
      { label: tr('ui.log.result.alt'), name: 'isSuccess', type: 'select', options: results },
      { label: tr('ui.log.operator'), name: 'creatorName' },
      { label: tr('ui.log.operator.account'), name: 'creatorCode' },
      { label: tr('ui.log.request.path'), name: 'requestUri', wide: true },
    ]"
    :columns="[
      { title: tr('ui.log.module'), dataIndex: 'moduleCode' },
      { title: tr('ui.log.operation.type'), dataIndex: 'optTypeCode' },
      { title: tr('ui.log.operator'), dataIndex: 'creatorName' },
      { title: tr('ui.log.request.path'), dataIndex: 'requestUri' },
      { title: tr('ui.log.result.alt'), dataIndex: 'isSuccess', statusColors: { Y: 'success', N: 'error' } },
      { title: tr('ui.log.failure.reason'), dataIndex: 'errorMsg', format: failureReason, ellipsis: false },
      { title: tr('ui.log.duration.ms'), dataIndex: 'executionTime' },
      { title: tr('ui.file.created'), dataIndex: 'createTime' },
    ]"
    :fields="[]"
  />
</template>
