<script setup lang="ts">
import {
  Button as AButton,
  Card as ACard,
  Col as ACol,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  Row as ARow,
  Select as ASelect,
  Space as ASpace,
  TabPane as ATabPane,
  Table as ATable,
  Tabs as ATabs,
  Tree as ATree,
} from 'ant-design-vue'
import { tr } from '../../../composables/translations'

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

const resourceColumns = computed(() => ([
  { title: tr('ui.system.feature.code'), dataIndex: 'funcCode', ellipsis: true },
  { title: tr('ui.file.type'), dataIndex: 'opType', width: 110 },
  { title: tr('ui.system.resource.code'), dataIndex: 'resourceCode', ellipsis: true },
  { title: tr('ui.system.resource.name'), dataIndex: 'resourceName', ellipsis: true },
]))

async function loadOptions<T extends DataRecord>(path: string, scope: string | undefined) {
  const options: T[] = []
  const pageSize = 100
  for (let pageNum = 1; pageNum <= 5; pageNum++) {
    const page = await fetchPage<T>(path, { orgId: scope, pageNum, pageSize })
    const rows = page.list ?? []
    options.push(...rows)
    if (rows.length < pageSize || (page.total && options.length >= page.total)) break
  }
  return options
}

async function loadBaseOptions() {
  const scope = orgId.value
  const [roles, users] = await Promise.all([
    loadOptions<RoleOption>('/auth/role/pageList', scope),
    loadOptions<UserOption>('/auth/user/pageList', scope),
  ])
  if (scope !== orgId.value) return
  roleOptions.value = roles
  userOptions.value = users
}

async function loadRoleAuth() {
  if (!formState.partyCode) {
    message.warning(tr('ui.system.select.a.role'))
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
    message.error(error instanceof Error ? error.message : tr('ui.role-workspace.could.not.load.role.grants'))
  } finally {
    loading.value = false
  }
}

async function loadUserRoles() {
  if (!formState.userCode) {
    message.warning(tr('ui.system.select.a.user'))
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
    message.error(error instanceof Error ? error.message : tr('ui.system.could.not.load.user.roles'))
  } finally {
    loading.value = false
  }
}

async function saveRoleAuth() {
  if (!canSaveRoleAuth.value) {
    message.warning(tr('ui.system.missing.authorization.update.permission'))
    return
  }
  if (!formState.partyCode) {
    message.warning(tr('ui.system.select.a.role'))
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
    message.success(tr('ui.system.role.permissions.saved'))
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.system.could.not.save.role.permissions'))
  } finally {
    saving.value = false
  }
}

async function saveUserRoleBinding() {
  if (saving.value || loading.value) return
  if (!canSaveUserRoles.value) {
    message.warning(tr('ui.system.missing.authorization.update.permission'))
    return
  }
  if (!formState.userCode) {
    message.warning(tr('ui.system.select.a.user'))
    return
  }
  saving.value = true
  try {
    await saveUserRoles({
      orgId: orgId.value,
      userCode: formState.userCode,
      roleCodeList: selectedUserRoleCodes.value,
    })
    message.success(tr('ui.system.user.roles.saved'))
  } catch (error: unknown) {
    message.error(error instanceof Error ? error.message : tr('ui.system.could.not.save.user.roles'))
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
    message.error(error instanceof Error ? error.message : tr('ui.system.unable.to.load.initial.data'))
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
            <h2>{{ tr('ui.system.permissions') }}</h2>
            <p>{{ tr('ui.system.manage.role.features.resources.and.user.assignments') }}</p>
          </div>
        </div>
      </template>

      <a-tabs v-model:active-key="activeTab">
        <a-tab-pane key="role" :tab="tr('ui.shell.authorization')">
          <a-form layout="vertical" class="admin-inline-form">
            <a-row :gutter="16">
              <a-col :xs="24" :md="8">
                <a-form-item :label="tr('ui.monitor.role')" required>
                  <a-select
                    v-model:value="formState.partyCode"
                    show-search
                    :placeholder="tr('ui.system.select.role')"
                    :options="roleOptions.map(item => ({ label: `${item.roleName} (${item.roleCode})`, value: item.roleCode }))"
                  />
                </a-form-item>
              </a-col>
              <a-col :xs="24" :md="8">
                <a-form-item :label="tr('ui.system.current.context')">
                  <a-input :value="orgId || '-'" disabled />
                </a-form-item>
              </a-col>
            </a-row>
            <a-space>
              <a-button :loading="loading" @click="loadRoleAuth">{{ tr('ui.system.load.permissions') }}</a-button>
              <a-button type="primary" :loading="saving" :disabled="!canSaveRoleAuth || !grantRevision || loading" @click="saveRoleAuth">
                {{ tr('ui.system.save.permissions') }}
              </a-button>
            </a-space>
          </a-form>

          <a-row :gutter="[16, 16]" class="admin-section">
            <a-col :xs="24" :xl="9">
              <a-card class="admin-section-card" :title="tr('ui.system.feature.permissions')">
                <a-tree
                  v-if="functionTreeData.length > 0"
                  :checked-keys="{ checked: selectedFuncCodes, halfChecked: [] }"
                  check-strictly
                  @check="checkFunctions"
                  checkable
                  default-expand-all
                  :tree-data="functionTreeData"
                />
                <a-empty v-else :description="tr('ui.system.no.features.available.define.features.first')" />
              </a-card>
            </a-col>
            <a-col :xs="24" :xl="15">
              <a-card class="admin-section-card" :title="tr('ui.system.resource.permissions')">
                <a-table
                  class="inner-table admin-data-table"
                  size="small"
                  row-key="key"
                  :pagination="{ pageSize: 12 }"
                  :row-selection="{ selectedRowKeys: selectedResourceKeys, onChange: (keys: (string | number)[]) => { selectedResourceKeys = keys.map(String) } }"
                  :data-source="resourceTableData"
                  :columns="resourceColumns"
                  :scroll="{ x: 'max-content' }"
                >
                  <template #emptyText>
                    <a-empty :description="tr('ui.system.no.resources.available.add.resources.first')" />
                  </template>
                </a-table>
              </a-card>
            </a-col>
          </a-row>
        </a-tab-pane>

        <a-tab-pane key="user" :tab="tr('ui.system.user.roles')">
          <a-form layout="vertical" class="admin-inline-form">
            <a-row :gutter="16">
              <a-col :xs="24" :md="8">
                <a-form-item :label="tr('common.user')" required>
                  <a-select
                    v-model:value="formState.userCode"
                    show-search
                    :placeholder="tr('ui.system.select.user')"
                    :options="userOptions.map(item => ({ label: `${item.userName} (${item.userCode})`, value: item.userCode }))"
                  />
                </a-form-item>
              </a-col>
              <a-col :xs="24" :md="8">
                <a-form-item :label="tr('ui.system.assign.roles')">
                  <a-select
                    v-model:value="selectedUserRoleCodes"
                    mode="multiple"
                    :placeholder="tr('ui.system.choose.roles.to.assign')"
                    :options="roleOptions.map(item => ({ label: `${item.roleName} (${item.roleCode})`, value: item.roleCode }))"
                  />
                </a-form-item>
              </a-col>
            </a-row>
            <a-space>
              <a-button :loading="loading" @click="loadUserRoles">{{ tr('ui.system.load.assignments') }}</a-button>
              <a-button type="primary" :loading="saving" :disabled="!canSaveUserRoles" @click="saveUserRoleBinding">
                {{ tr('ui.system.save.assignments') }}
              </a-button>
            </a-space>
          </a-form>
        </a-tab-pane>
      </a-tabs>
    </a-card>
  </AdminLayout>
</template>
