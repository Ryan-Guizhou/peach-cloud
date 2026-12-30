<script setup lang="ts">
import {
  Alert as AAlert,
  Button as AButton,
  Card as ACard,
  Checkbox as ACheckbox,
  Empty as AEmpty,
  Form as AForm,
  FormItem as AFormItem,
  Input as AInput,
  InputSearch as AInputSearch,
  Modal as AModal,
  Popconfirm as APopconfirm,
  Select as ASelect,
  Space as ASpace,
  Spin as ASpin,
  Switch as ASwitch,
  Table as ATable,
  Textarea as ATextarea,
  Tree as ATree,
} from 'ant-design-vue'
import { tr } from '../../../composables/translations'

import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { message, Modal, type FormInstance } from 'ant-design-vue'
import AdminLayout from '../../../layouts/admin/index.vue'
import { usePermission } from '../../../composables/usePermission'
import { deleteById } from '../../../api/admin'
import { fetchRoles, fetchWorkspace, fetchMembers, saveRole, postWorkspace, previewCalibration, type RoleRecord, type RoleWorkspace, type RoleMembers, type Calibration, type GrantCommand } from '../../../api/role-workspace'
import { buildFunctionTree, type FunctionNode } from '../function/tree'
import { resourceKey, grantKey, mergeVisibleChecks } from './state'

type PageChange = { current?: number; pageSize?: number }
type MemberChange = { target: { checked: boolean } }
const { hasPermission } = usePermission()
const canAuthorize = computed(() => hasPermission('authorization:update'))
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '' })
const roles = ref<RoleRecord[]>([])
const total = ref(0)
const selectedRoleId = ref('')
const workspace = ref<RoleWorkspace>()
const listLoading = ref(false)
const workspaceLoading = ref(false)
const listError = ref('')
const workspaceError = ref('')
const saving = ref(false)
const funcCodes = ref<string[]>([])
const resourceKeys = ref<string[]>([])
const functionSearch = ref('')
const selectedFunction = ref('')
const expanded = ref<string[]>([])
const resourceType = ref<string>()
const resourceSearch = ref('')
const resourcePage = ref(1)
const editingOpen = ref(false)
const roleForm = reactive<Partial<RoleRecord>>({})
const roleFormRef = ref<FormInstance>()
const membersOpen = ref(false)
const membersLoading = ref(false)
const membersError = ref('')
const members = ref<RoleMembers>()
const memberCodes = ref<string[]>([])
const memberSearch = ref('')
const defaultOpen = ref(false)
const defaultUrl = ref('')
const calibration = ref<Calibration>()
const calibrationOpen = ref(false)
const calibrating = ref(false)
let listRequest: AbortController | undefined
let workspaceRequest: AbortController | undefined
let memberRequest: AbortController | undefined
let disposed = false
const errorText = (error: unknown) => error instanceof Error ? error.message : tr('ui.system.request.failed.try.again')
const same = (a: string[], b: string[]) => JSON.stringify([...a].sort()) === JSON.stringify([...b].sort())
const dirty = computed(() => !!workspace.value && (!same(funcCodes.value, workspace.value.funcCodes) || !same(resourceKeys.value, workspace.value.resourceGrants.map(grantKey))))
const roleColumns = computed(() => ([{ title: tr('ui.system.role.name'), dataIndex: 'roleName', ellipsis: true }, { title: tr('ui.shell.actions'), dataIndex: 'actions', width: 190 }]))
const resourceColumns = computed(() => ([{ title: tr('ui.system.code'), dataIndex: 'resourceCode', ellipsis: true }, { title: tr('ui.file.name'), dataIndex: 'resourceName', ellipsis: true }, { title: tr('ui.system.grant'), dataIndex: 'grant', width: 70 }]))
const resourceRows = computed(() => {
  const definitions = (workspace.value?.resources ?? []).map(row => ({ ...row, key: resourceKey(row.funcCode, row.resourceType, row.resourceCode), invalid: false }))
  const known = new Set(definitions.map(row => row.key))
  const orphaned = (workspace.value?.resourceGrants ?? []).filter(row => !known.has(grantKey(row))).map(row => ({ resourceId: grantKey(row), funcCode: row.funcCode, resourceType: row.opType, resourceCode: row.resourceCode, resourceName: tr('ui.system.0.inactive', [row.resourceName || row.resourceCode]), key: grantKey(row), invalid: true }))
  return [...definitions, ...orphaned]
})
const filteredResources = computed(() => resourceRows.value.filter(row => row.funcCode === selectedFunction.value && (!resourceType.value || row.resourceType === resourceType.value) && `${row.resourceCode} ${row.resourceName}`.toLowerCase().includes(resourceSearch.value.trim().toLowerCase())))
const rawTree = computed(() => {
  const all = [...(workspace.value?.functions ?? [])]
  const present = new Set(all.map(row => row.funcCode))
  for (const code of funcCodes.value) if (!present.has(code)) all.push({ funcId: `missing:${code}`, funcCode: code, funcName: tr('ui.system.inactive.feature') })
  return buildFunctionTree(all, functionSearch.value)
})
function treeNodes(nodes: FunctionNode[]): { key: string; title: string; children: ReturnType<typeof treeNodes>; selectable: boolean }[] {
  return nodes.map(node => ({ key: node.record.funcCode, title: `${node.title}${node.anomaly ? tr('ui.system.invalid.hierarchy.alt') : ''}`, children: treeNodes(node.children), selectable: true }))
}
const tree = computed(() => treeNodes(rawTree.value))
const visibleFunctions = computed(() => { const all: string[] = []; const visit = (nodes: ReturnType<typeof treeNodes>) => nodes.forEach(node => { all.push(node.key); visit(node.children) }); visit(tree.value); return all })
const userOptions = computed(() => {
  const all = [...(members.value?.users ?? [])]
  const known = new Set(all.map(row => row.userCode))
  for (const code of members.value?.userCodes ?? []) if (!known.has(code)) all.push({ userCode: code, userName: tr('ui.system.unavailable.user.removable') })
  return all.filter(row => `${row.userCode} ${row.userName ?? ''}`.toLowerCase().includes(memberSearch.value.toLowerCase()))
})
const defaultOptions = computed(() => [{ value: '', label: tr('ui.system.workspace.default') }, ...(workspace.value?.menus ?? []).filter(row => row.menuUrl).map(row => ({ value: row.menuUrl ?? '', label: `${row.menuName} · ${row.menuUrl}` }))])
function confirmDiscard(): Promise<boolean> {
  if (!dirty.value) return Promise.resolve(true)
  return new Promise(resolve => Modal.confirm({ title: tr('ui.system.unsaved.permissions'), content: tr('ui.system.continuing.discards.pending.permission.changes.for.this'), okText: tr('ui.system.discard.and.continue'), cancelText: tr('ui.system.stay.on.this.role'), onOk: () => resolve(true), onCancel: () => resolve(false) }))
}
async function loadRoles() {
  listRequest?.abort(); const current = new AbortController(); listRequest = current
  listLoading.value = true; listError.value = ''
  try {
    const page = await fetchRoles({ ...query }, current.signal)
    if (disposed || current.signal.aborted) return
    roles.value = page.list ?? page.result ?? []; total.value = page.total ?? page.topTotal ?? 0
    if (!selectedRoleId.value && roles.value[0]) await selectRole(roles.value[0].roleId)
  } catch (error: unknown) { if (!disposed && !current.signal.aborted) { listError.value = errorText(error); roles.value = []; total.value = 0 } }
  finally { if (!disposed && listRequest === current) listLoading.value = false }
}
async function selectRole(id: string, force = false) {
  if (!force && (id === selectedRoleId.value || !(await confirmDiscard()))) return
  workspaceRequest?.abort(); const current = new AbortController(); workspaceRequest = current
  selectedRoleId.value = id; workspace.value = undefined; workspaceLoading.value = true; workspaceError.value = ''
  funcCodes.value = []; resourceKeys.value = []; functionSearch.value = ''; resourceSearch.value = ''
  try {
    const result = await fetchWorkspace(id, current.signal)
    if (disposed || current.signal.aborted) return
    workspace.value = result; funcCodes.value = [...result.funcCodes]; resourceKeys.value = result.resourceGrants.map(grantKey)
    expanded.value = result.functions.map(row => row.funcCode)
    selectedFunction.value = result.resourceGrants[0]?.funcCode ?? result.functions.find(row => row.funcType !== 'CATALOG')?.funcCode ?? result.functions[0]?.funcCode ?? ''
  } catch (error: unknown) { if (!disposed && !current.signal.aborted) workspaceError.value = errorText(error) }
  finally { if (!disposed && workspaceRequest === current) workspaceLoading.value = false }
}
function checkFunctions(keys: (string | number)[] | { checked: (string | number)[] }) {
  if (!canAuthorize.value || saving.value) return
  const checked = (Array.isArray(keys) ? keys : keys.checked).map(String)
  const previous = new Set(funcCodes.value)
  funcCodes.value = mergeVisibleChecks(funcCodes.value, visibleFunctions.value, checked)
  const removed = new Set([...previous].filter(code => !funcCodes.value.includes(code)))
  const removedResources = new Set(resourceRows.value.filter(row => removed.has(row.funcCode)).map(row => row.key))
  resourceKeys.value = resourceKeys.value.filter(key => !removedResources.has(key))
}
function toggleResource(key: string, funcCode: string, checked: boolean) {
  if (!canAuthorize.value || saving.value) return
  if (checked && !funcCodes.value.includes(funcCode)) { message.warning(tr('ui.system.select.the.resource.s.parent.feature.first')); return }
  resourceKeys.value = checked ? [...new Set([...resourceKeys.value, key])] : resourceKeys.value.filter(value => value !== key)
}
function command(): GrantCommand {
  if (!workspace.value) throw new Error(tr('ui.system.choose.a.role.first'))
  return { roleId: selectedRoleId.value, revision: workspace.value.revision, funcCodes: [...funcCodes.value], resourceKeys: [...resourceKeys.value] }
}
async function saveGrants() {
  if (saving.value || !workspace.value || !canAuthorize.value) return
  saving.value = true
  try { await postWorkspace('saveGrants', command()); if (!disposed) { message.success(tr('ui.system.permissions.saved')); await selectRole(selectedRoleId.value, true) } }
  catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { saving.value = false }
}
async function calibrate() {
  if (!workspace.value || !canAuthorize.value) return
  calibrating.value = true
  try { const result = await previewCalibration(command()); if (!disposed) { calibration.value = result; calibrationOpen.value = true } }
  catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { calibrating.value = false }
}
function applyCalibration() {
  const result = calibration.value
  if (!result) return
  funcCodes.value = funcCodes.value.filter(code => !result.removedFuncCodes.includes(code))
  resourceKeys.value = resourceKeys.value.filter(key => !result.removedResourceKeys.includes(key))
  calibrationOpen.value = false
  message.success(tr('ui.system.changes.applied.to.draft.select.grant.to'))
}
async function editRole(row?: RoleRecord) {
  if (!hasPermission(row ? 'role:update' : 'role:add')) return
  Object.keys(roleForm).forEach(key => delete roleForm[key])
  Object.assign(roleForm, row ?? { roleCode: '', roleName: '', roleType: 'CUSTOM', roleScope: 'ORG', roleDesc: '' })
  editingOpen.value = true; roleFormRef.value?.clearValidate()
}
async function saveRoleForm() {
  if (saving.value) return
  try { await roleFormRef.value?.validate() } catch { return }
  saving.value = true
  try {
    await saveRole({ roleId: roleForm.roleId, roleName: roleForm.roleName, roleDesc: roleForm.roleDesc, roleType: roleForm.roleType, roleScope: roleForm.roleScope })
    if (!disposed) { message.success(tr('ui.system.role.saved')); editingOpen.value = false; if (workspace.value && workspace.value.role.roleId === roleForm.roleId) Object.assign(workspace.value.role, roleForm); await loadRoles() }
  } catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { saving.value = false }
}
async function removeRole(row: RoleRecord) {
  if (saving.value || !hasPermission('role:delete')) return
  saving.value = true
  try {
    await deleteById('/auth/role/delById', 'roleId', row.roleId)
    if (!disposed) { message.success(tr('ui.system.role.deleted')); if (row.roleId === selectedRoleId.value) { selectedRoleId.value = ''; workspace.value = undefined }; await loadRoles() }
  } catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { saving.value = false }
}
async function openMembers(row: RoleRecord) {
  if (row.roleId !== selectedRoleId.value) await selectRole(row.roleId)
  if (row.roleId !== selectedRoleId.value) return
  membersOpen.value = true; membersLoading.value = true; membersError.value = ''; members.value = undefined; memberSearch.value = ''
  memberRequest?.abort(); const current = new AbortController(); memberRequest = current
  try { const result = await fetchMembers(row.roleId, current.signal); if (!disposed && !current.signal.aborted) { members.value = result; memberCodes.value = [...result.userCodes] } }
  catch (error: unknown) { if (!disposed && !current.signal.aborted) membersError.value = errorText(error) }
  finally { if (!disposed && memberRequest === current) membersLoading.value = false }
}
function toggleMember(code: string, checked: boolean) { memberCodes.value = checked ? [...new Set([...memberCodes.value, code])] : memberCodes.value.filter(value => value !== code) }
async function saveMembers() {
  if (!members.value || saving.value || !canAuthorize.value) return
  saving.value = true
  try { await postWorkspace('saveMembers', { roleId: selectedRoleId.value, revision: members.value.revision, userCodes: [...memberCodes.value] }); if (!disposed) { message.success(tr('ui.system.role.members.saved')); membersOpen.value = false } }
  catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { saving.value = false }
}
async function openDefault(row: RoleRecord) {
  if (!(await confirmDiscard())) return
  await selectRole(row.roleId, true)
  if (!workspace.value) return
  defaultUrl.value = workspace.value.role.skipUrl ?? ''; defaultOpen.value = true
}
async function saveDefault() {
  if (!workspace.value || saving.value || !hasPermission('role:update')) return
  saving.value = true
  try { await postWorkspace('saveDefault', { roleId: selectedRoleId.value, revision: workspace.value.revision, skipUrl: defaultUrl.value }); if (!disposed) { message.success(tr('ui.system.default.menu.saved')); defaultOpen.value = false; await selectRole(selectedRoleId.value, true) } }
  catch (error: unknown) { if (!disposed) message.error(errorText(error)) }
  finally { saving.value = false }
}
watch([selectedFunction, resourceType, resourceSearch], () => { resourcePage.value = 1 })
watch(functionSearch, () => { expanded.value = workspace.value?.functions.map(row => row.funcCode) ?? [] })
onMounted(loadRoles)
onBeforeRouteLeave(confirmDiscard)
onBeforeUnmount(() => { disposed = true; listRequest?.abort(); workspaceRequest?.abort(); memberRequest?.abort() })
</script>

<template>
  <AdminLayout responsive>
    <div class="role-heading"><h2>{{ tr('ui.shell.roles') }}</h2><p>{{ tr('ui.system.select.a.role.to.manage.members.and') }}</p></div>
    <a-alert v-if="workspaceError" type="error" :message="workspaceError" show-icon><template #action><a-button @click="selectRole(selectedRoleId, true)">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
    <div class="role-workspace">
      <a-card class="role-list-panel" :title="tr('ui.system.roles')" size="small">
        <template #extra><a-button v-if="hasPermission('role:add')" type="primary" size="small" :disabled="saving" @click="editRole()">{{ tr('ui.system.add') }}</a-button></template>
        <a-input-search v-model:value="query.keyword" :aria-label="tr('ui.system.role.keyword')" :placeholder="tr('ui.system.role.code.or.name')" allow-clear @search="query.pageNum = 1; loadRoles()" />
        <a-alert v-if="listError" :message="listError" type="error"><template #action><a-button @click="loadRoles">{{ tr('ui.log.retry') }}</a-button></template></a-alert>
        <a-table class="role-table" :columns="roleColumns" :data-source="roles" row-key="roleId" :loading="listLoading" size="small" bordered :row-selection="{ type: 'radio', selectedRowKeys: selectedRoleId ? [selectedRoleId] : [], onChange: (keys: (string | number)[]) => { if (!saving) selectRole(String(keys[0])) }, getCheckboxProps: () => ({ disabled: saving }) }" :pagination="{ current: query.pageNum, pageSize: query.pageSize, total, size: 'small', showSizeChanger: false }" @change="(page: PageChange) => { query.pageNum = page.current ?? 1; loadRoles() }">
          <template #emptyText><a-empty :description="listError ? tr('ui.system.could.not.load.roles.try.again') : tr('ui.system.no.matching.roles')" /></template>
          <template #bodyCell="{ column, record }">
            <template v-if="column.dataIndex === 'roleName'"><span :title="record.roleCode">{{ record.roleName }}</span><small class="role-code">{{ record.roleCode }}</small></template>
            <a-space v-else-if="column.dataIndex === 'actions'" :size="0" wrap>
              <a-button v-if="hasPermission('role:update')" type="link" size="small" :disabled="saving" @click="editRole(record as RoleRecord)">{{ tr('common.edit') }}</a-button>
              <a-button v-if="canAuthorize" type="link" size="small" :disabled="saving" @click="openMembers(record as RoleRecord)">{{ tr('common.user') }}</a-button>
              <a-button v-if="hasPermission('role:update')" type="link" size="small" :disabled="saving" @click="openDefault(record as RoleRecord)">{{ tr('ui.system.default.menu') }}</a-button>
              <a-popconfirm v-if="hasPermission('role:delete')" :title="tr('ui.system.delete.this.role')" :description="tr('ui.system.remove.members.and.permissions.first')" @confirm="removeRole(record as RoleRecord)"><a-button type="link" danger size="small" :disabled="saving">{{ tr('ui.shell.delete') }}</a-button></a-popconfirm>
            </a-space>
          </template>
        </a-table>
      </a-card>
      <a-card class="function-grant-panel" :title="workspace ? tr('ui.system.features.0', [workspace.role.roleName]) : tr('ui.system.feature.alt')" size="small">
        <template #extra><a-button v-if="canAuthorize" type="primary" size="small" :loading="saving" :disabled="!workspace || !dirty || workspaceLoading" @click="saveGrants">{{ tr('ui.system.grant') }}</a-button></template>
        <a-input-search v-model:value="functionSearch" :aria-label="tr('ui.system.feature.keyword')" :placeholder="tr('ui.system.feature.code.or.name')" allow-clear />
        <p class="grant-note">{{ tr('ui.system.select.each.node.individually.selecting.a.folder') }}<span v-if="dirty">{{ tr('ui.system.unsaved.permissions.alt') }}</span></p>
        <a-spin :spinning="workspaceLoading"><a-tree v-if="workspace && tree.length" v-model:expanded-keys="expanded" :tree-data="tree" :checked-keys="{ checked: funcCodes, halfChecked: [] }" :selected-keys="selectedFunction ? [selectedFunction] : []" :checkable="canAuthorize" check-strictly block-node :disabled="saving" @check="checkFunctions" @select="(keys: (string | number)[]) => selectedFunction = String(keys[0] ?? '')" /><a-empty v-else :description="workspace ? tr('ui.system.no.matching.features') : tr('ui.system.choose.a.role.first')" /></a-spin>
      </a-card>
      <a-card class="resource-grant-panel" :title="tr('ui.system.resources')" size="small">
        <template #extra><a-button v-if="canAuthorize" size="small" :loading="calibrating" :disabled="!workspace || saving || workspaceLoading" @click="calibrate">{{ tr('ui.system.reconcile') }}</a-button></template>
        <div class="resource-toolbar"><a-select v-model:value="resourceType" :aria-label="tr('ui.system.resource.type')" :options="[{ value: 'BUTTON', label: tr('ui.system.button') }, { value: 'API', label: tr('ui.system.api.endpoint') }]" :placeholder="tr('ui.system.all.types')" allow-clear /><a-input v-model:value="resourceSearch" :aria-label="tr('ui.system.resource.keyword')" :placeholder="tr('ui.system.resource.code.or.name')" allow-clear /></div>
        <p class="grant-note">{{ selectedFunction || tr('ui.system.select.a.node.in.the.feature.tree') }}</p>
        <p v-if="resourceRows.some(item => item.funcCode === selectedFunction && item.resourceCode === 'GET:/api/auth/dashboard/global')" class="grant-note">
          {{ tr('ui.system.page.views.cover.only.the.current.user') }}
        </p>
        <a-table :columns="resourceColumns" :data-source="filteredResources" row-key="key" :loading="workspaceLoading" size="small" bordered :pagination="{ current: resourcePage, pageSize: 10, size: 'small', showSizeChanger: false }" @change="(page: PageChange) => resourcePage = page.current ?? 1">
          <template #emptyText><a-empty :description="tr('ui.system.no.matching.resources.for.this.feature')" /></template>
          <template #bodyCell="{ column, record }"><a-switch v-if="column.dataIndex === 'grant'" :checked="resourceKeys.includes(record.key)" :disabled="!canAuthorize || saving || (record.invalid && !resourceKeys.includes(record.key))" :aria-label="tr('ui.system.grant.0', [record.resourceName])" @change="(value: boolean | string | number) => toggleResource(record.key, record.funcCode, Boolean(value))" /></template>
        </a-table>
      </a-card>
    </div>
    <a-modal v-model:open="editingOpen" :title="roleForm.roleId ? tr('ui.system.edit.role') : tr('ui.system.add.role')" :confirm-loading="saving" :mask-closable="false" :closable="!saving" :cancel-button-props="{ disabled: saving }" @ok="saveRoleForm">
      <a-form ref="roleFormRef" :model="roleForm" layout="vertical">
        <a-form-item :label="tr('ui.system.role.code')"><a-input :value="roleForm.roleCode" disabled :placeholder="tr('ui.shell.generated.on.save')" /></a-form-item>
        <a-form-item :label="tr('ui.system.role.name')" name="roleName" :rules="[{ required: true, whitespace: true, message: tr('ui.system.enter.role.name') }]"><a-input v-model:value="roleForm.roleName" :maxlength="64" /></a-form-item>
        <a-form-item :label="tr('ui.system.role.scope')" name="roleScope"><a-input v-model:value="roleForm.roleScope" :maxlength="20" /></a-form-item>
        <a-form-item :label="tr('ui.system.role.type')" name="roleType"><a-input v-model:value="roleForm.roleType" :maxlength="20" /></a-form-item>
        <a-form-item :label="tr('ui.shell.description')" name="roleDesc"><a-textarea v-model:value="roleForm.roleDesc" :maxlength="64" /></a-form-item>
      </a-form>
    </a-modal>
    <a-modal v-model:open="membersOpen" :title="tr('ui.system.role.members')" :confirm-loading="saving" :ok-button-props="{ disabled: !members || membersLoading || !canAuthorize }" :mask-closable="false" :closable="!saving" :cancel-button-props="{ disabled: saving }" @ok="saveMembers">
      <a-input-search v-model:value="memberSearch" :aria-label="tr('ui.system.filter.members')" :placeholder="tr('ui.system.user.code.or.name')" allow-clear />
      <a-alert v-if="membersError" :message="membersError" type="error" />
      <a-spin :spinning="membersLoading"><div class="member-list"><a-checkbox v-for="user in userOptions" :key="user.userCode" :checked="memberCodes.includes(user.userCode)" :disabled="saving" @change="(event: MemberChange) => toggleMember(user.userCode, event.target.checked)">{{ user.userName || user.userCode }} · {{ user.userCode }}</a-checkbox><a-empty v-if="!membersLoading && !userOptions.length" :description="tr('ui.system.no.matching.users')" /></div></a-spin>
    </a-modal>
    <a-modal v-model:open="defaultOpen" :title="tr('ui.system.default.menu')" :confirm-loading="saving" :closable="!saving" :mask-closable="false" :cancel-button-props="{ disabled: saving }" @ok="saveDefault">
      <p>{{ tr('ui.system.applies.only.to.users.with.one.role') }}</p><a-select v-model:value="defaultUrl" :aria-label="tr('ui.system.role.default.menu')" :options="defaultOptions" class="default-menu-select" show-search option-filter-prop="label" /><p class="grant-note">{{ tr('ui.system.only.active.menus.from.saved.grants.are') }}</p>
    </a-modal>
    <a-modal v-model:open="calibrationOpen" :title="tr('ui.system.preview.permission.changes')" :ok-text="tr('ui.system.apply.to.draft')" @ok="applyCalibration">
      <p>{{ tr('ui.system.removes.invalid.features.and.resources.outside.selected') }}</p>
      <p>{{ tr('ui.system.features.to.remove') }}{{ calibration?.removedFuncCodes.length ?? 0 }}{{ tr('ui.system.resources.to.remove') }}{{ calibration?.removedResourceKeys.length ?? 0 }}。</p>
      <ul v-if="calibration?.removedFuncCodes.length"><li v-for="code in calibration.removedFuncCodes" :key="code">{{ code }}</li></ul>
      <ul v-if="calibration?.removedResourceKeys.length"><li v-for="key in calibration.removedResourceKeys" :key="key">{{ resourceRows.find(row => row.key === key)?.resourceName || tr('ui.system.inactive.resource') }}</li></ul>
      <a-alert type="info" :message="tr('ui.system.select.grant.to.save.after.applying.no')" />
    </a-modal>
  </AdminLayout>
</template>
<style scoped>
.role-heading { margin-bottom: 20px; }
.role-heading h2 { margin: 0 0 6px; font-size: 22px; }
.role-heading p { margin: 0; color: var(--color-text-muted); }
.role-workspace { display: grid; grid-template-columns: minmax(340px, 1.1fr) minmax(280px, 1fr) minmax(290px, 1fr); gap: 16px; }
.role-workspace :deep(.ant-card) { min-width: 0; min-height: 560px; }
.role-workspace :deep(.ant-tree) { max-height: 65vh; overflow: auto; }
.role-table { margin-top: var(--space-6); }
.role-table :deep(.ant-btn-link) { padding-inline: 3px; font-size: 12px; }
.role-code { display: block; color: var(--color-text-muted); font-size: 11px; overflow-wrap: anywhere; }
.grant-note { margin: 12px 0; font-size: 12px; color: var(--color-text-muted); overflow-wrap: anywhere; }
.grant-note span { display: block; color: var(--color-accent-strong); }
.resource-toolbar { display: flex; gap: 8px; flex-wrap: wrap; }
.resource-toolbar :deep(.ant-select) { width: 115px; }
.resource-toolbar :deep(.ant-input-affix-wrapper) { flex: 1; min-width: 130px; }
.member-list { display: flex; flex-direction: column; gap: 12px; min-height: 80px; max-height: 420px; overflow: auto; padding: 16px 0; }
.default-menu-select { width: 100%; }
@media (max-width: 1300px) { .role-workspace { grid-template-columns: minmax(0, 1fr); } .role-workspace :deep(.ant-card) { min-height: 0; } }
</style>
