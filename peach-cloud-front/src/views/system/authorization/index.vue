<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'

import {
  fetchPage,
  fetchUserRoles,
  saveUserRoles,
  type DataRecord,
} from '../../../api/admin'
import { fetchWorkspace, postWorkspace } from '../../../api/role-workspace'
import { resourceKey } from '../role/state'
import { buildFunctionTree, type FunctionNode } from '../function/tree'
import type { FunctionDefinition } from '../../../api/function'
import AdminLayout from '../../../layouts/admin/index.vue'
import { usePermission } from '../../../composables/usePermission'
import { useAuthStore } from '../../../stores/auth'

interface RoleOption extends DataRecord {
  roleId: string
  roleCode: string
  roleName: string
}

interface UserOption extends DataRecord {
  userCode: string
  userName: string
}

interface ResourceOption extends DataRecord {
  funcCode: string
  resourceType: string
  resourceCode: string
  resourceName?: string
}

const authStore = useAuthStore()
const { hasPermission } = usePermission()

const activeTab = ref<'role' | 'user'>('role')
const loading = ref(false)
const saving = ref(false)
const grantRevision = ref('')
const loadedRoleId = ref('')
const roleOptions = ref<RoleOption[]>([])
const userOptions = ref<UserOption[]>([])
const functionOptions = ref<FunctionDefinition[]>([])
const resourceOptions = ref<ResourceOption[]>([])
const selectedFuncCodes = ref<string[]>([])
const selectedResourceKeys = ref<string[]>([])
const selectedUserRoleCodes = ref<string[]>([])

const formState = reactive({
  partyCode: '',
  userCode: '',
})

const orgId = computed(() => authStore.session?.orgId ?? '')

const canSaveRoleAuth = computed(() => hasPermission('authorization:update'))
const canSaveUserRoles = computed(() => hasPermission('authorization:update'))

function grantTree(nodes: FunctionNode[]): { key: string; title: string; children: ReturnType<typeof grantTree>; disabled: boolean }[] {
  return nodes.map(node => ({
    key: node.record.funcCode,
    title: node.title,
    children: grantTree(node.children),
    disabled: Number(node.record.isDisable) === 1,
  }))
}
const functionTreeData = computed(() => grantTree(buildFunctionTree(functionOptions.value)))

function checkFunctions(value: { checked: (string | number)[] } | (string | number)[]) {
  selectedFuncCodes.value = (Array.isArray(value) ? value : value.checked).map(String)
}

const resourceTableData = computed(() => resourceOptions.value.map(item => ({
  key: resourceKey(item.funcCode, item.resourceType, item.resourceCode),
  funcCode: item.funcCode,
  opType: item.resourceType,
  resourceCode: item.resourceCode,
  resourceName: item.resourceName ?? '',
})))

const resourceColumns = [
  { title: '功能编码', dataIndex: 'funcCode', ellipsis: true },
  { title: '类型', dataIndex: 'opType', width: 110 },
  { title: '资源编码', dataIndex: 'resourceCode', ellipsis: true },
  { title: '资源名称', dataIndex: 'resourceName', ellipsis: true },
]

function buildScopeQuery(extra: DataRecord = {}): DataRecord {
  return {
    orgId: orgId.value,
    pageNum: 1,
    pageSize: 500,
    ...extra,
  }
}

async function loadBaseOptions() {
  const [roles, users] = await Promise.all([
    fetchPage<RoleOption>('/auth/role/pageList', buildScopeQuery()),
    fetchPage<UserOption>('/auth/user/pageList', buildScopeQuery()),
  ])
  roleOptions.value = roles.list ?? []
  userOptions.value = users.list ?? []
}

async function loadRoleAuth() {
  if (!formState.partyCode) {
    message.warning('请选择角色')
    return
  }
  loading.value = true
  try {
    const target = roleOptions.value.find(role => role.roleCode === formState.partyCode)
    if (!target) return
    const snapshot = await fetchWorkspace(target.roleId)
    if (formState.partyCode !== target.roleCode) return
    loadedRoleId.value = target.roleId
    grantRevision.value = snapshot.revision
    functionOptions.value = snapshot.functions
    resourceOptions.value = snapshot.resources
    selectedFuncCodes.value = snapshot.funcCodes
    selectedResourceKeys.value = snapshot.resourceGrants.map(item => resourceKey(item.funcCode, item.opType, item.resourceCode))
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '加载角色授权失败')
  } finally {
    loading.value = false
  }
}

async function loadUserRoles() {
  if (!formState.userCode) {
    message.warning('请选择用户')
    return
  }
  loading.value = true
  try {
    const records = await fetchUserRoles({
      orgId: orgId.value,
      partyCode: formState.userCode,
      partyType: 'USER',
    })
    selectedUserRoleCodes.value = records
      .map(item => String(item.roleCode ?? ''))
      .filter(item => item.length > 0)
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '加载用户角色失败')
  } finally {
    loading.value = false
  }
}

async function saveRoleAuth() {
  if (!canSaveRoleAuth.value) {
    message.warning('缺少 authorization:update 权限')
    return
  }
  if (!formState.partyCode) {
    message.warning('请选择角色')
    return
  }
  if (saving.value || loading.value || !loadedRoleId.value || !grantRevision.value) return
  saving.value = true
  try {
    await postWorkspace('saveGrants', {
      roleId: loadedRoleId.value,
      revision: grantRevision.value,
      funcCodes: selectedFuncCodes.value,
      resourceKeys: selectedResourceKeys.value,
    })
    await loadRoleAuth()
    message.success('角色授权保存成功')
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '角色授权保存失败')
  } finally {
    saving.value = false
  }
}

async function saveUserRoleBinding() {
  if (saving.value || loading.value) return
  if (!canSaveUserRoles.value) {
    message.warning('缺少 authorization:update 权限')
    return
  }
  if (!formState.userCode) {
    message.warning('请选择用户')
    return
  }
  saving.value = true
  try {
    await saveUserRoles({
      orgId: orgId.value,
      userCode: formState.userCode,
      roleCodeList: selectedUserRoleCodes.value,
    })
    message.success('用户角色绑定保存成功')
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '用户角色绑定保存失败')
  } finally {
    saving.value = false
  }
}

watch(() => formState.partyCode, () => {
  loadedRoleId.value = ''
  grantRevision.value = ''
  selectedFuncCodes.value = []
  selectedResourceKeys.value = []
})

watch(() => formState.userCode, () => {
  selectedUserRoleCodes.value = []
})

watch(selectedFuncCodes, (current, previous) => {
  const removed = new Set(previous.filter(code => !current.includes(code)))
  const removedKeys = new Set(resourceTableData.value.filter(item => removed.has(item.funcCode)).map(item => item.key))
  selectedResourceKeys.value = selectedResourceKeys.value.filter(key => !removedKeys.has(key))
})

onMounted(async () => {
  loading.value = true
  try {
    await loadBaseOptions()
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : '加载基础数据失败')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <AdminLayout>
    <a-card class="admin-page-card">
      <template #title>
        <div class="page-heading">
          <div>
            <h2>权限授权</h2>
            <p>维护角色功能/资源授权与用户角色绑定，变更会写入授权日志并刷新在线用户权限缓存。</p>
          </div>
        </div>
      </template>

      <a-tabs v-model:active-key="activeTab">
        <a-tab-pane key="role" tab="角色授权">
          <a-form layout="vertical" class="admin-inline-form">
            <a-row :gutter="16">
              <a-col :xs="24" :md="8">
                <a-form-item label="角色" required>
                  <a-select
                    v-model:value="formState.partyCode"
                    show-search
                    placeholder="选择角色"
                    :options="roleOptions.map(item => ({ label: `${item.roleName} (${item.roleCode})`, value: item.roleCode }))"
                  />
                </a-form-item>
              </a-col>
              <a-col :xs="24" :md="8">
                <a-form-item label="当前上下文">
                  <a-input :value="orgId || '-'" disabled />
                </a-form-item>
              </a-col>
            </a-row>
            <a-space>
              <a-button :loading="loading" @click="loadRoleAuth">读取授权</a-button>
              <a-button type="primary" :loading="saving" :disabled="!canSaveRoleAuth || !grantRevision || loading" @click="saveRoleAuth">
                保存授权
              </a-button>
            </a-space>
          </a-form>

          <a-row :gutter="[16, 16]" class="admin-section">
            <a-col :xs="24" :xl="9">
              <a-card class="admin-section-card" title="功能授权">
                <a-tree
                  v-if="functionTreeData.length > 0"
                  :checked-keys="{ checked: selectedFuncCodes, halfChecked: [] }"
                  check-strictly
                  @check="checkFunctions"
                  checkable
                  default-expand-all
                  :tree-data="functionTreeData"
                />
                <a-empty v-else description="暂无可授权功能，请先在功能定义中维护。" />
              </a-card>
            </a-col>
            <a-col :xs="24" :xl="15">
              <a-card class="admin-section-card" title="资源授权">
                <a-table
                  class="inner-table admin-data-table"
                  size="small"
                  row-key="key"
                  :pagination="{ pageSize: 12 }"
                  :row-selection="{ selectedRowKeys: selectedResourceKeys, onChange: (keys: string[]) => { selectedResourceKeys = keys } }"
                  :data-source="resourceTableData"
                  :columns="resourceColumns"
                  :scroll="{ x: 'max-content' }"
                >
                  <template #emptyText>
                    <a-empty description="暂无可授权资源，请先在资源管理中维护。" />
                  </template>
                </a-table>
              </a-card>
            </a-col>
          </a-row>
        </a-tab-pane>

        <a-tab-pane key="user" tab="用户角色">
          <a-form layout="vertical" class="admin-inline-form">
            <a-row :gutter="16">
              <a-col :xs="24" :md="8">
                <a-form-item label="用户" required>
                  <a-select
                    v-model:value="formState.userCode"
                    show-search
                    placeholder="选择用户"
                    :options="userOptions.map(item => ({ label: `${item.userName} (${item.userCode})`, value: item.userCode }))"
                  />
                </a-form-item>
              </a-col>
              <a-col :xs="24" :md="8">
                <a-form-item label="绑定角色">
                  <a-select
                    v-model:value="selectedUserRoleCodes"
                    mode="multiple"
                    placeholder="选择要绑定的角色"
                    :options="roleOptions.map(item => ({ label: `${item.roleName} (${item.roleCode})`, value: item.roleCode }))"
                  />
                </a-form-item>
              </a-col>
            </a-row>
            <a-space>
              <a-button :loading="loading" @click="loadUserRoles">读取绑定</a-button>
              <a-button type="primary" :loading="saving" :disabled="!canSaveUserRoles" @click="saveUserRoleBinding">
                保存绑定
              </a-button>
            </a-space>
          </a-form>
        </a-tab-pane>
      </a-tabs>
    </a-card>
  </AdminLayout>
</template>
