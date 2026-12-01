<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { message, type FormInstance } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { fetchPage, postRecord, deleteById, type DataRecord } from '../../../api/admin'
import { usePermission } from '../../../composables/usePermission'

interface Organization extends DataRecord {
  orgId: string
  orgCode: string
  orgName: string
  orgType?: string
  orgLevel?: number
  orgMode?: string
  sortNum?: number
  version?: number
  canCreateChild?: boolean
  canUpdate?: boolean
  canDelete?: boolean
}

const { hasPermission } = usePermission()
const rows = ref<Organization[]>([])
const query = reactive({ pageNum: 1, pageSize: 10, orgName: '' })
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const errorMessage = ref('')
const modalOpen = ref(false)
const editing = ref<Organization>()
const parent = ref<Organization>()
const formRef = ref<FormInstance>()
const form = reactive({ orgCode: '', orgName: '', sortNum: 0 })
const columns = [
  { title: '机构名称', dataIndex: 'orgName', width: 240 },
  { title: '机构编码', dataIndex: 'orgCode', width: 180 },
  { title: '层级', dataIndex: 'orgLevel', width: 80 },
  { title: '状态', dataIndex: 'status', width: 100 },
  { title: '排序', dataIndex: 'sortNum', width: 80 },
  { title: '操作', dataIndex: 'actions', width: 240 },
]
let generation = 0
let disposed = false

async function loadData() {
  const request = ++generation
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await fetchPage<Organization>('/auth/organization/pageList', { ...query })
    if (disposed || request !== generation) return
    rows.value = result.list ?? []
    total.value = result.total ?? 0
    if (rows.value.length === 0 && total.value > 0 && query.pageNum > 1) {
      query.pageNum = Math.max(1, Math.ceil(total.value / query.pageSize))
      await loadData()
    }
  } catch (error: unknown) {
    if (disposed || request !== generation) return
    rows.value = []
    total.value = 0
    errorMessage.value = error instanceof Error ? error.message : '加载机构失败'
  } finally {
    if (!disposed && request === generation) loading.value = false
  }
}

function canCreate(row: Organization) {
  return row.canCreateChild === true && hasPermission('organization:add')
}

function canUpdate(row: Organization) {
  return row.canUpdate === true && row.version != null && hasPermission('organization:update')
}

function canDelete(row: Organization) {
  return row.canDelete === true && hasPermission('organization:delete')
}

function openCreate(row: Organization) {
  if (!canCreate(row) || saving.value) return
  editing.value = undefined
  parent.value = row
  Object.assign(form, { orgCode: '', orgName: '', sortNum: 0 })
  formRef.value?.clearValidate()
  modalOpen.value = true
}

function openEdit(row: Organization) {
  if (!canUpdate(row) || saving.value) return
  editing.value = row
  parent.value = undefined
  Object.assign(form, { orgCode: row.orgCode, orgName: row.orgName, sortNum: row.sortNum ?? 0 })
  formRef.value?.clearValidate()
  modalOpen.value = true
}

async function save() {
  const target = editing.value
  const parentNode = parent.value
  if (saving.value || (target ? !canUpdate(target) : !parentNode || !canCreate(parentNode))) return
  try { await formRef.value?.validate() } catch { return }
  saving.value = true
  try {
    if (target) {
      await postRecord('/auth/organization/update', { orgId: target.orgId, version: target.version, orgName: form.orgName, sortNum: form.sortNum })
    } else if (parentNode) {
      await postRecord('/auth/organization/add', { parentOrgId: parentNode.orgId, orgCode: form.orgCode, orgName: form.orgName, sortNum: form.sortNum })
    }
    if (disposed) return
    message.success('保存成功')
    modalOpen.value = false
    await loadData()
  } catch (error: unknown) {
    if (!disposed) message.error(error instanceof Error ? error.message : '保存机构失败')
  } finally {
    if (!disposed) saving.value = false
  }
}

async function remove(row: Organization) {
  if (!canDelete(row) || saving.value) return
  saving.value = true
  try {
    await deleteById('/auth/organization/delById', 'orgId', row.orgId)
    if (disposed) return
    message.success('删除成功')
    await loadData()
  } catch (error: unknown) {
    if (!disposed) message.error(error instanceof Error ? error.message : '删除机构失败')
  } finally {
    if (!disposed) saving.value = false
  }
}

function search() {
  query.pageNum = 1
  void loadData()
}

function paginate(page: { current?: number; pageSize?: number }) {
  query.pageNum = page.current ?? 1
  query.pageSize = page.pageSize ?? 10
  void loadData()
}

onMounted(() => { void loadData() })
onBeforeUnmount(() => { disposed = true; generation++ })
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div><h2>机构管理</h2><p>按当前租户与授权范围维护机构。技术根不能编辑或删除。</p></div>
          <a-button :loading="loading" @click="loadData">刷新</a-button>
        </div>
      </template>
      <a-form layout="inline" class="organization-filters" @finish="search">
        <a-form-item label="机构名称"><a-input v-model:value="query.orgName" allow-clear :maxlength="128" /></a-form-item>
        <a-form-item><a-button type="primary" html-type="submit">查询</a-button></a-form-item>
      </a-form>
      <a-table :columns="columns" :data-source="rows" row-key="orgId" :loading="loading" :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, showSizeChanger: true }" :scroll="{ x: 'max-content' }" @change="paginate">
        <template #emptyText>
          <a-result v-if="errorMessage" status="warning" title="机构加载失败" :sub-title="errorMessage"><template #extra><a-button @click="loadData">重新加载</a-button></template></a-result>
          <a-empty v-else description="当前授权范围内暂无机构" />
        </template>
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'orgName'"><a-space>{{ record.orgName }}<a-tag v-if="record.orgType === 'ROOT'">技术根</a-tag></a-space></template>
          <template v-else-if="column.dataIndex === 'status'"><a-tag>{{ record.status === 'ENABLE' ? '启用' : record.status === 'DISABLE' ? '停用' : record.status }}</a-tag></template>
          <template v-else-if="column.dataIndex === 'actions'">
            <a-space wrap>
              <a-button v-if="canCreate(record as Organization)" type="link" :disabled="saving" @click="openCreate(record as Organization)">新增子机构</a-button>
              <a-button v-if="canUpdate(record as Organization)" type="link" :disabled="saving" @click="openEdit(record as Organization)">编辑</a-button>
              <a-popconfirm v-if="canDelete(record as Organization)" title="确认删除该机构？" description="存在成员、子机构、角色或业务数据的机构不能删除。" :disabled="saving" @confirm="remove(record as Organization)">
                <a-button type="link" danger :disabled="saving">删除</a-button>
              </a-popconfirm>
              <span v-if="!canCreate(record as Organization) && !canUpdate(record as Organization) && !canDelete(record as Organization)">—</span>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>
    <a-modal v-model:open="modalOpen" :title="editing ? '编辑机构' : '新增子机构'" :confirm-loading="saving" :mask-closable="!saving" :closable="!saving" :cancel-button-props="{ disabled: saving }" @ok="save">
      <a-form ref="formRef" :model="form" layout="vertical" :disabled="saving">
        <a-form-item v-if="parent" label="父机构"><a-input :value="parent.orgName" disabled /></a-form-item>
        <a-form-item label="机构编码" name="orgCode" :rules="[{ required: true, whitespace: true, message: '请输入机构编码' }, { max: 64 }]"><a-input v-model:value="form.orgCode" :maxlength="64" :disabled="Boolean(editing)" /></a-form-item>
        <a-form-item label="机构名称" name="orgName" :rules="[{ required: true, whitespace: true, message: '请输入机构名称' }, { max: 128 }]"><a-input v-model:value="form.orgName" :maxlength="128" /></a-form-item>
        <a-form-item label="排序" name="sortNum"><a-input-number v-model:value="form.sortNum" :min="0" :max="2147483647" :precision="0" /></a-form-item>
      </a-form>
    </a-modal>
  </AdminLayout>
</template>

<style scoped>
.organization-filters { margin-bottom: 20px; }
</style>
