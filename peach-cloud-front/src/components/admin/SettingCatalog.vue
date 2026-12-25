<script setup lang="ts">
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
    columns: fields.filter(item => item.type !== 'textarea').map(item => ({ title: item.label, dataIndex: item.name })) }
}
const panels = computed<Panel[]>(() => {
  if (props.kind === 'dict') return [
    panel('main', '字典管理', 'dict', '/setting/dict/type', [
      { ...field('字典编码', 'dictCode', true), createOnly: true }, field('字典名称', 'dictName', true),
      field('模块编码', 'moduleCode'), field('排序', 'sortOrder', false, 'number'), choice('状态', 'status', statuses, true),
    ], '维护稳定业务编码；程序依赖的编码受保护，展示文案可以调整。'),
    panel('items', '字典项', 'dict', '/setting/dict/item', [
      { ...field('字典编码', 'dictCode', true), createOnly: true }, { ...field('项编码', 'itemCode', true), createOnly: true },
      field('项值', 'itemValue', true), field('国际化Key', 'messageKey'), field('排序', 'sortOrder', false, 'number'),
      choice('状态', 'status', statuses, true),
    ], '字典项用于固定业务分类，国际化Key关联公共翻译。'),
  ]
  if (props.kind === 'quickCode') {
    const parameter = panel('main', '业务参数', 'quickCode', '/setting/quickCode', [
      { ...field('参数编码', 'code', true), createOnly: true }, field('参数名称', 'name', true),
      field('模块编码', 'moduleCode'), choice('值类型', 'valueType', parameterTypes),
      { ...field('参数值', 'value', false, 'textarea'), nullable: true },
      { ...field('默认值', 'defaultValue', false, 'textarea'), nullable: true },
      { ...field('最小值', 'minValue', false, 'number'), nullable: true },
      { ...field('最大值', 'maxValue', false, 'number'), nullable: true },
      choice('允许公开读取', 'publicFlag', flags, true), choice('状态', 'status', statuses, true),
    ], '快码管理全平台业务参数；修改成功后后续请求立即生效。')
    parameter.endpoint = { pageList: '/setting/quickCode/pageList', selectById: '/setting/quickCode/selectById',
      add: '/setting/quickCode/add', update: '/setting/quickCode/update', delById: '/setting/quickCode/delById', idField: 'id' }
    return [parameter]
  }
  if (props.kind === 'valueSet') {
    return [
      panel('main', '值集管理', 'valueSet', '/setting/valueSet', [
        { ...field('值集编码', 'valueSetCode', true), createOnly: true }, field('值集名称', 'valueSetName', true),
        field('模块编码', 'moduleCode'), choice('来源类型', 'sourceType', sourceTypes),
        field('来源编码', 'sourceCode'), field('描述', 'description', false, 'textarea'), choice('状态', 'status', statuses, true),
      ], '静态项使用CUSTOM；引用字典使用DICT与字典编码；动态来源使用DYNAMIC与ORGANIZATION、ROLE或USER。'),
      panel('items', '值集项', 'valueSet', '/setting/valueSet/item', [
        { ...field('值集编码', 'valueSetCode', true), createOnly: true }, { ...field('项编码', 'itemCode', true), createOnly: true },
        field('项值', 'itemValue', true), field('国际化Key', 'messageKey'), field('排序', 'sortOrder', false, 'number'),
        choice('是否可见', 'visibleFlag', flags, true), choice('状态', 'status', statuses, true),
      ], '只维护自定义静态来源的候选项。'),
    ]
  }
  if (props.kind === 'ipWhitelist') {
    return [
      panel('main', 'IP 白名单', 'ipWhitelist', '/setting/ipWhitelist', [
        field('IP地址或网段', 'ipAddress', true), field('说明', 'ipDesc', false, 'textarea'), choice('状态', 'status', statuses, true),
      ], '支持IPv4、IPv6单地址和CIDR网段；保存成功后立即应用到网关。'),
    ]
  }
  return [
    panel('main', '多语言管理', 'multiMessage', '/setting/multiMessage/language', [
      { ...field('语言编码', 'languageCode', true), createOnly: true }, field('语言名称', 'languageName', true),
      field('本地名称', 'nativeName'), choice('默认标识', 'defaultFlag', flags, true),
      choice('状态', 'status', statuses, true), field('排序', 'sortOrder', false, 'number'),
    ], '全平台公共语言，缺失翻译回退默认语言。'),
    panel('messages', '文案翻译', 'multiMessage', '/setting/multiMessage/message', [
      { ...field('消息Key', 'messageKey', true), createOnly: true }, { ...field('语言编码', 'locale', true), createOnly: true },
      field('模块编码', 'moduleCode'), choice('使用范围', 'usageScope', scopes),
      choice('文案类型', 'messageType', messageTypes),
      field('文案内容', 'messageContent', true, 'textarea'), choice('状态', 'status', statuses, true),
    ], '按前端、后端和共用分类维护；保存成功后在线页面重新加载翻译。'),
  ]
})
</script>
<template>
  <AdminLayout>
    <IpPolicyControl v-if="kind === 'ipWhitelist'" />
    <a-tabs v-model:active-key="active">
      <a-tab-pane v-for="item in panels" :key="item.key" :tab="t(item.title)">
        <CrudPage embedded :title="item.title" :description="item.description" row-key="id"
          :permission-prefix="item.permission" :endpoint="item.endpoint" :columns="item.columns" :fields="item.fields"
          :filters="kind === 'quickCode' ? [{label:'查询',name:'keyword'}] : item.fields.filter(field => ['dictCode','valueSetCode','moduleCode','usageScope','messageType','locale'].includes(field.name))">
          <template v-if="kind === 'valueSet' && item.key === 'main'" #rowActions="{ record }">
            <a-button type="link" @click="previewCode = String(record.valueSetCode)">{{ t('预览选项') }}</a-button>
          </template>
        </CrudPage>
      </a-tab-pane>
    </a-tabs>
    <ValueSetPreview v-if="previewCode" :key="previewCode" :code="previewCode" @close="previewCode = ''" />
  </AdminLayout>
</template>
