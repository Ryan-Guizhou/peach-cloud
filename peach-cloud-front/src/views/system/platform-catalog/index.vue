<script setup lang="ts">
import GlobalNavigation from './GlobalNavigation.vue'
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { usePermission } from '../../../composables/usePermission'
import { fetchCatalog, saveCatalog, deleteCatalog, type CatalogKind, type CatalogScope, type GlobalFunction, type GlobalResource } from '../../../api/platform-catalog'

const { hasPermission } = usePermission()
const kind = ref<CatalogKind>('function')
const scope = ref<CatalogScope>()
const query = reactive({ pageNum: 1, pageSize: 20, keyword: '' })
const functions = ref<GlobalFunction[]>([])
const resources = ref<GlobalResource[]>([])
const selectedFunction = ref<GlobalFunction>()
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const editor = ref(false)
const editMode = ref(false)
const defaultFunction = (): GlobalFunction => ({ funcCode: '', funcName: '', funcScope: 'TENANT', isGrantable: 0, isRequired: 0, isDisable: 0 })
const defaultResource = (): GlobalResource => ({ funcId: '', resourceType: 'BUTTON', resourceCode: '', resourceName: '', resourceScope: 'TENANT', isGrantable: 0, isRequired: 0, isDisable: 0, isPrivileged: 1 })
const functionForm = ref(defaultFunction())
const resourceForm = ref(defaultResource())
const scopes = [{ label: '平台', value: 'PLATFORM' }, { label: '租户', value: 'TENANT' }, { label: '共享', value: 'SHARED' }]
const flags = [{ label: '否', value: 0 }, { label: '是', value: 1 }]
const canWrite = computed(() => hasPermission('platformCatalog:write'))
let generation = 0

const columns = computed(() => kind.value === 'function' ? [
  { title: '功能编码', dataIndex: 'funcCode' },
  { title: '功能名称', dataIndex: 'funcName' },
  { title: '功能ID', dataIndex: 'funcId' },
  { title: '父功能ID', dataIndex: 'parentFuncId' },
  { title: '范围', dataIndex: 'funcScope' },
  { title: '能力属性', dataIndex: 'flags' },
  { title: '操作', dataIndex: 'actions', width: 270 },
] : [
  { title: '资源编码', dataIndex: 'resourceCode' },
  { title: '资源名称', dataIndex: 'resourceName' },
  { title: '所属功能', dataIndex: 'funcCode' },
  { title: '类型', dataIndex: 'resourceType' },
  { title: '范围', dataIndex: 'resourceScope' },
  { title: '能力属性', dataIndex: 'flags' },
  { title: '操作', dataIndex: 'actions', width: 140 },
])
const rows = computed(() => kind.value === 'function' ? functions.value : resources.value)

async function load() {
  if (!hasPermission('platformCatalog:view')) return
  const request = ++generation
  const target = kind.value
  loading.value = true
  error.value = ''
  try {
    const filter = { ...query, scope: scope.value, funcId: target === 'resource' ? selectedFunction.value?.funcId : undefined }
    if (target === 'function') {
      const result = await fetchCatalog<GlobalFunction>(target, filter)
      if (request !== generation) return
      functions.value = result.list
      total.value = result.total
    } else {
      const result = await fetchCatalog<GlobalResource>(target, filter)
      if (request !== generation) return
      resources.value = result.list
      total.value = result.total
    }
  } catch (cause: unknown) {
    if (request === generation) {
      functions.value = []
      resources.value = []
      total.value = 0
      error.value = cause instanceof Error ? cause.message : '加载全局目录失败'
    }
  } finally {
    if (request === generation) loading.value = false
  }
}

function search() {
  query.pageNum = 1
  void load()
}

function switchKind(value: string) {
  kind.value = value === 'resource' ? 'resource' : 'function'
  selectedFunction.value = undefined
  query.keyword = ''
  scope.value = undefined
  search()
}

function openResources(row: GlobalFunction) {
  switchKind('resource')
  selectedFunction.value = row
  search()
}

function create(parent?: GlobalFunction) {
  editMode.value = false
  if (kind.value === 'function') {
    functionForm.value = { ...defaultFunction(), parentFuncId: parent?.funcId, funcScope: parent?.funcScope ?? 'TENANT' }
  } else {
    resourceForm.value = { ...defaultResource(), funcId: selectedFunction.value?.funcId ?? '', resourceScope: selectedFunction.value?.funcScope ?? 'TENANT' }
  }
  editor.value = true
}

function edit(row: GlobalFunction | GlobalResource) {
  editMode.value = true
  if (kind.value === 'function') functionForm.value = { ...(row as GlobalFunction) }
  else resourceForm.value = { ...(row as GlobalResource) }
  editor.value = true
}

async function save() {
  if (!canWrite.value || saving.value) return
  const payload = kind.value === 'function' ? functionForm.value : resourceForm.value
  if (kind.value === 'function' ? !functionForm.value.funcCode.trim() || !functionForm.value.funcName.trim()
      : !resourceForm.value.funcId.trim() || !resourceForm.value.resourceCode.trim() || !resourceForm.value.resourceName.trim()) {
    message.warning('请填写必填字段')
    return
  }
  saving.value = true
  try {
    await saveCatalog(kind.value, editMode.value ? 'update' : 'add', payload)
    editor.value = false
    message.success('定义已保存')
    await load()
  } catch (cause: unknown) {
    message.error(cause instanceof Error ? cause.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function remove(row: GlobalFunction | GlobalResource) {
  const id = kind.value === 'function' ? (row as GlobalFunction).funcId : (row as GlobalResource).resourceId
  if (!canWrite.value || !id || row.version == null || saving.value) return
  saving.value = true
  try {
    await deleteCatalog(kind.value, id, row.version)
    message.success('定义已删除')
    await load()
  } catch (cause: unknown) {
    message.error(cause instanceof Error ? cause.message : '删除失败')
  } finally {
    saving.value = false
  }
}

function paginate(page: { current?: number; pageSize?: number }) {
  query.pageNum = page.current ?? 1
  query.pageSize = page.pageSize ?? 20
  void load()
}

onMounted(() => { void load() })
onBeforeUnmount(() => { generation++ })
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div><h2>全局功能与资源目录</h2><p>维护平台统一的功能及资源定义，不直接授予租户或角色。</p></div>
          <a-button v-if="canWrite" type="primary" @click="create()">新增{{ kind === 'function' ? '功能' : '资源' }}</a-button>
        </div>
      </template>
      <a-tabs :active-key="kind" @change="switchKind">
        <a-tab-pane key="function" tab="功能定义" />
        <a-tab-pane key="resource" tab="资源定义" />
      </a-tabs>
      <a-form layout="inline" @finish="search">
        <a-form-item label="关键词"><a-input v-model:value="query.keyword" :maxlength="128" allow-clear /></a-form-item>
        <a-form-item label="权限范围"><a-select v-model:value="scope" :options="scopes" allow-clear style="width:120px" /></a-form-item>
        <a-form-item><a-button type="primary" html-type="submit">查询</a-button></a-form-item>
        <a-form-item v-if="selectedFunction"><a-tag closable @close="selectedFunction = undefined; search()">{{ selectedFunction.funcName }}</a-tag></a-form-item>
      </a-form>
      <a-alert v-if="error" type="error" :message="error" show-icon />
      <a-table :columns="columns" :data-source="rows" :row-key="kind === 'function' ? 'funcId' : 'resourceId'" :loading="loading" :scroll="{ x: 1050 }"
        :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true }" @change="paginate">
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'flags'">
            <a-space wrap><a-tag>{{ record.isDisable === 1 ? '禁用' : '启用' }}</a-tag>
              <a-tag v-if="record.isGrantable === 1" color="blue">可下发</a-tag>
              <a-tag v-if="record.isRequired === 1" color="green">必需</a-tag>
              <a-tag v-if="record.isPrivileged === 1" color="orange">敏感</a-tag></a-space>
          </template>
          <template v-else-if="column.dataIndex === 'actions'">
            <a-space wrap>
              <a-button v-if="kind === 'function'" type="link" @click="openResources(record as GlobalFunction)">资源</a-button>
              <a-button v-if="kind === 'function' && canWrite" type="link" @click="create(record as GlobalFunction)">子功能</a-button>
              <a-button v-if="canWrite" type="link" @click="edit(record)">编辑</a-button>
              <a-popconfirm v-if="canWrite" title="删除此全局定义？已有引用时后端将拒绝。" @confirm="remove(record)">
                <a-button danger type="link">删除</a-button>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>
    <a-modal v-model:open="editor" :title="(editMode ? '编辑' : '新增') + (kind === 'function' ? '全局功能' : '全局资源')" :confirm-loading="saving" :mask-closable="!saving" @ok="save">
      <a-alert type="info" show-icon message="定义编码、类型及范围创建后不可变更；已有关联引用的授权属性禁止直接修改。" />
      <a-form v-if="kind === 'function'" layout="vertical">
        <a-form-item label="功能编码" required><a-input v-model:value="functionForm.funcCode" :disabled="editMode" :maxlength="128" /></a-form-item>
        <a-form-item label="功能名称" required><a-input v-model:value="functionForm.funcName" :maxlength="128" /></a-form-item>
        <a-form-item label="功能描述"><a-textarea v-model:value="functionForm.funcDesc" :maxlength="500" /></a-form-item>
        <a-form-item label="父功能ID"><a-input v-model:value="functionForm.parentFuncId" :maxlength="32" allow-clear /></a-form-item>
        <a-form-item label="权限范围"><a-select v-model:value="functionForm.funcScope" :options="scopes" :disabled="editMode" /></a-form-item>
        <a-form-item label="允许下发"><a-radio-group v-model:value="functionForm.isGrantable" :options="flags" /></a-form-item>
        <a-form-item label="新租户必需"><a-radio-group v-model:value="functionForm.isRequired" :options="flags" /></a-form-item>
        <a-form-item label="禁用"><a-radio-group v-model:value="functionForm.isDisable" :options="flags" /></a-form-item>
      </a-form>
      <a-form v-else layout="vertical">
        <a-form-item label="所属功能ID" required><a-input v-model:value="resourceForm.funcId" :disabled="editMode" :maxlength="32" /></a-form-item>
        <a-form-item label="资源类型"><a-select v-model:value="resourceForm.resourceType" :disabled="editMode" :options="[{label:'API',value:'API'},{label:'按钮',value:'BUTTON'},{label:'字段',value:'FIELD'}]" /></a-form-item>
        <a-form-item label="资源编码" required><a-input v-model:value="resourceForm.resourceCode" :disabled="editMode" :maxlength="255" placeholder="API 示例：GET:/api/auth/user/pageList" /></a-form-item>
        <a-form-item label="资源名称" required><a-input v-model:value="resourceForm.resourceName" :maxlength="128" /></a-form-item>
        <a-form-item label="权限范围"><a-select v-model:value="resourceForm.resourceScope" :options="scopes" :disabled="editMode" /></a-form-item>
        <a-form-item label="允许下发"><a-radio-group v-model:value="resourceForm.isGrantable" :options="flags" /></a-form-item>
        <a-form-item label="新租户必需"><a-radio-group v-model:value="resourceForm.isRequired" :options="flags" /></a-form-item>
        <a-form-item label="敏感资源"><a-radio-group v-model:value="resourceForm.isPrivileged" :options="flags" /></a-form-item>
        <a-form-item label="禁用"><a-radio-group v-model:value="resourceForm.isDisable" :options="flags" /></a-form-item>
      </a-form>
    </a-modal>
    <GlobalNavigation />
  </AdminLayout>
</template>
