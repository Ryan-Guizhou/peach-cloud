<script setup lang="ts">
import { Button as AButton, TabPane as ATabPane, Tabs as ATabs } from 'ant-design-vue'
import { tr } from '../../composables/translations'

import { computed, ref } from 'vue'
import { useValueSet } from '../../composables/useValueSet'
import ValueSetPreview from './ValueSetPreview.vue'
import CrudPage from './CrudPage.vue'
import IpPolicyControl from './IpPolicyControl.vue'
import type { CrudColumn, CrudField } from './CrudPage.vue'
import type { CrudEndpoint } from '../../api/admin'
import AdminLayout from '../../layouts/admin/index.vue'
import { useLocale } from '../../composables/useLocale'
const props = defineProps<{ kind: 'quickCode' | 'dict' | 'valueSet' | 'multiMessage' | 'ipWhitelist' }>()
const { t } = useLocale()
interface Panel { key: string; title: string; description: string; permission: string; endpoint: CrudEndpoint; fields: CrudField[]; columns: CrudColumn[] }
const active = ref('main')
const previewCode = ref('')
const statuses = useValueSet('SETTING_STATUS_OPTIONS')
const flags = useValueSet('BOOLEAN_FLAG_OPTIONS', ['quickCode', 'multiMessage', 'valueSet'].includes(props.kind))
const parameterTypes = useValueSet('PARAM_TYPE_OPTIONS', props.kind === 'quickCode')
const sourceTypes = useValueSet('SET_SOURCE_OPTIONS', props.kind === 'valueSet')
const scopes = useValueSet('TEXT_SCOPE_OPTIONS', props.kind === 'multiMessage')
const messageTypes = useValueSet('TEXT_TYPE_OPTIONS', props.kind === 'multiMessage')

function choice(label: string, name: string, source: ReturnType<typeof useValueSet>, numeric = false): CrudField {
  const options = source.options.value.map(({ value, label }) => ({ value: numeric ? Number(value) : value, label }))
  return { label, name, type: 'select', required: true, options, optionError: source.error.value }
}

function field(label: string, name: string, required = false, type: CrudField['type'] = 'text', options?: CrudField['options']): CrudField {
  return { label, name, required, type, options }
}
function endpoint(root: string): CrudEndpoint {
  return { pageList: root + '/pageList', add: root + '/save', update: root + '/update',
    delById: root + '/delete', idField: 'id', deleteMode: 'body-list' }
}
function panel(key: string, title: string, permission: string, root: string, fields: CrudField[], description: string): Panel {
  return { key, title, permission, endpoint: endpoint(root), fields, description,
    columns: fields.filter(item => item.type !== 'textarea' || item.name === 'messageContent').map(item => ({ title: item.label, dataIndex: item.name })) }
}
const panels = computed<Panel[]>(() => {
  if (props.kind === 'dict') return [
    panel('main', tr('catalog.dictionary.title'), 'dict', '/setting/dict/type', [
      { ...field(tr('ui.shell.dictionary.code'), 'dictCode', true), createOnly: true }, field(tr('ui.shell.dictionary.name'), 'dictName', true),
      field(tr('ui.shell.module'), 'moduleCode'), field(tr('ui.shell.order'), 'sortOrder', false, 'number'), choice(tr('ui.shell.status'), 'status', statuses, true),
    ], tr('ui.shell.maintain.stable.business.codes.and.their.display')),
    panel('items', tr('catalog.dictionary.items'), 'dict', '/setting/dict/item', [
      { ...field(tr('ui.shell.dictionary.code'), 'dictCode', true), createOnly: true }, { ...field(tr('ui.shell.item.code'), 'itemCode', true), createOnly: true },
      field(tr('ui.shell.item.value'), 'itemValue', true), field(tr('ui.shell.translation.key'), 'messageKey'), field(tr('ui.shell.order'), 'sortOrder', false, 'number'),
      choice(tr('ui.shell.status'), 'status', statuses, true),
    ], tr('ui.shell.maintain.fixed.business.classifications.and.link.their')),
  ]
  if (props.kind === 'quickCode') {
    const parameter = panel('main', tr('catalog.parameters.title'), 'quickCode', '/setting/quickCode', [
      { ...field(tr('ui.shell.parameter.code'), 'code', true), createOnly: true }, field(tr('ui.shell.parameter.name'), 'name', true),
      field(tr('ui.shell.module'), 'moduleCode'), choice(tr('ui.shell.value.type'), 'valueType', parameterTypes),
      { ...field(tr('ui.shell.value'), 'value', false, 'textarea'), nullable: true },
      { ...field(tr('ui.shell.default.value'), 'defaultValue', false, 'textarea'), nullable: true },
      { ...field(tr('ui.shell.minimum'), 'minValue', false, 'number'), nullable: true },
      { ...field(tr('ui.shell.maximum'), 'maxValue', false, 'number'), nullable: true },
      choice(tr('ui.shell.publicly.readable'), 'publicFlag', flags, true), choice(tr('ui.shell.status'), 'status', statuses, true),
    ], tr('ui.shell.manage.platform.wide.business.parameters.successful.changes'))
    parameter.endpoint = { pageList: '/setting/quickCode/pageList', selectById: '/setting/quickCode/selectById',
      add: '/setting/quickCode/add', update: '/setting/quickCode/update', delById: '/setting/quickCode/delById', idField: 'id' }
    return [parameter]
  }
  if (props.kind === 'valueSet') {
    return [
      panel('main', tr('catalog.values.title'), 'valueSet', '/setting/valueSet', [
        { ...field(tr('ui.shell.value.set.code'), 'valueSetCode', true), createOnly: true }, field(tr('ui.shell.value.set.name'), 'valueSetName', true),
        field(tr('ui.shell.module'), 'moduleCode'), choice(tr('ui.shell.source.type'), 'sourceType', sourceTypes),
        field(tr('ui.shell.source.code'), 'sourceCode'), field(tr('ui.shell.description'), 'description', false, 'textarea'), choice(tr('ui.shell.status'), 'status', statuses, true),
      ], tr('ui.shell.choose.static.items.a.referenced.dictionary.or')),
      panel('items', tr('catalog.values.items'), 'valueSet', '/setting/valueSet/item', [
        { ...field(tr('ui.shell.value.set.code'), 'valueSetCode', true), createOnly: true }, { ...field(tr('ui.shell.item.code'), 'itemCode', true), createOnly: true },
        field(tr('ui.shell.item.value'), 'itemValue', true), field(tr('ui.shell.translation.key'), 'messageKey'), field(tr('ui.shell.order'), 'sortOrder', false, 'number'),
        choice(tr('ui.shell.visible'), 'visibleFlag', flags, true), choice(tr('ui.shell.status'), 'status', statuses, true),
      ], tr('ui.shell.maintain.options.for.custom.static.value.sets')),
    ]
  }
  if (props.kind === 'ipWhitelist') {
    return [
      panel('main', tr('ip.manage'), 'ipWhitelist', '/setting/ipWhitelist', [
        field(tr('ui.shell.ip.address.or.cidr'), 'ipAddress', true), field(tr('ui.ui.description'), 'ipDesc', false, 'textarea'), choice(tr('ui.shell.status'), 'status', statuses, true),
      ], tr('ui.shell.allow.ipv4.ipv6.addresses.and.cidr.networks')),
    ]
  }
  return [
    panel('main', tr('catalog.language.title'), 'multiMessage', '/setting/multiMessage/language', [
      { ...field(tr('ui.shell.locale'), 'languageCode', true), createOnly: true }, field(tr('ui.shell.language'), 'languageName', true),
      field(tr('ui.shell.native.name'), 'nativeName'), choice(tr('ui.shell.default'), 'defaultFlag', flags, true),
      choice(tr('ui.shell.status'), 'status', statuses, true), field(tr('ui.shell.order'), 'sortOrder', false, 'number'),
    ], tr('ui.shell.manage.platform.languages.missing.translations.fall.back')),
    panel('messages', tr('catalog.translations.title'), 'multiMessage', '/setting/multiMessage/message', [
      { ...field(tr('ui.shell.message.key'), 'messageKey', true), createOnly: true }, { ...field(tr('ui.shell.locale'), 'locale', true), createOnly: true },
      field(tr('ui.shell.module'), 'moduleCode'), choice(tr('ui.shell.usage.scope'), 'usageScope', scopes),
      choice(tr('ui.shell.message.type'), 'messageType', messageTypes),
      field(tr('ui.shell.translation'), 'messageContent', true, 'textarea'), choice(tr('ui.shell.status'), 'status', statuses, true),
    ], tr('catalog.translationHelp')),
  ]
})

function filtersFor(item: Panel): CrudField[] {
  if (props.kind === 'quickCode') return [field(tr('ui.shell.search'), 'keyword')]
  const filters = item.fields.filter(entry =>
    ['dictCode', 'valueSetCode', 'moduleCode', 'usageScope', 'messageType', 'locale'].includes(entry.name))
  if (item.key === 'messages') filters.unshift(field(tr('catalog.searchText'), 'keyword'))
  return filters
}
</script>
<template>
  <template v-if="kind === 'quickCode'">
    <CrudPage v-for="item in panels" :key="item.key" embedded :title="item.title" :description="item.description"
      row-key="id" :permission-prefix="item.permission" :endpoint="item.endpoint" :columns="item.columns"
      :fields="item.fields" :filters="filtersFor(item)" />
  </template>
  <AdminLayout v-else>
    <IpPolicyControl v-if="kind === 'ipWhitelist'" />
    <a-tabs v-model:active-key="active">
      <a-tab-pane v-for="item in panels" :key="item.key" :tab="t(item.title)">
        <CrudPage embedded :title="item.title" :description="item.description" row-key="id"
          :permission-prefix="item.permission" :endpoint="item.endpoint" :columns="item.columns" :fields="item.fields"
          :filters="filtersFor(item)">
          <template v-if="kind === 'valueSet' && item.key === 'main'" #rowActions="{ record }">
            <a-button type="link" @click="previewCode = String(record.valueSetCode)">{{ t('ui.shell.preview.options') }}</a-button>
          </template>
        </CrudPage>
      </a-tab-pane>
    </a-tabs>
    <ValueSetPreview v-if="previewCode" :key="previewCode" :code="previewCode" @close="previewCode = ''" />
  </AdminLayout>
</template>
