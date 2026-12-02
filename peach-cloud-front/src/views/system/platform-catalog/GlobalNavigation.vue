<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import { usePermission } from '../../../composables/usePermission'
import { fetchGlobalNavigation, saveGlobalNavigation, deleteGlobalNavigation, type NavigationKind, type GlobalMenu, type GlobalRoute } from '../../../api/platform-navigation'

const { hasPermission } = usePermission()
const kind = ref<NavigationKind>('router')
const query = reactive({ pageNum: 1, pageSize: 20, keyword: '' })
const menus = ref<GlobalMenu[]>([])
const routes = ref<GlobalRoute[]>([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const open = ref(false)
const updating = ref(false)
const emptyMenu = (): GlobalMenu => ({ menuCode: '', menuName: '', funcId: '', isLeaf: 1, sortNo: 0, isShow: 1, isDisable: 0 })
const emptyRoute = (): GlobalRoute => ({ routerCode: '', routerName: '', funcId: '', routerUrl: '', filePath: '', moduleCode: 'AUTH', routerLevel: 1, isCache: 0, isDisable: 0 })
const menuForm = ref(emptyMenu())
const routeForm = ref(emptyRoute())
const flags = [{ value: 0, label: '否' }, { value: 1, label: '是' }]
const canWrite = computed(() => hasPermission('platformCatalog:write'))
const rows = computed(() => kind.value === 'menu' ? menus.value : routes.value)
const columns = computed(() => kind.value === 'menu' ? [{ title: '菜单编码', dataIndex: 'menuCode' }, { title: '名称', dataIndex: 'menuName' }, { title: '页面地址', dataIndex: 'menuUrl' }, { title: '所属功能', dataIndex: 'funcId' }, { title: '状态', key: 'status' }, { title: '操作', key: 'actions' }] : [{ title: '路由编码', dataIndex: 'routerCode' }, { title: '名称', dataIndex: 'routerName' }, { title: '页面地址', dataIndex: 'routerUrl' }, { title: '本地组件', dataIndex: 'filePath' }, { title: '状态', key: 'status' }, { title: '操作', key: 'actions' }])
let generation = 0
async function load() {
  const current = ++generation
  loading.value = true; error.value = ''
  try {
    if (kind.value === 'menu') { const result = await fetchGlobalNavigation<GlobalMenu>('menu', query); if (current === generation) { menus.value = result.list; total.value = result.total } }
    else { const result = await fetchGlobalNavigation<GlobalRoute>('router', query); if (current === generation) { routes.value = result.list; total.value = result.total } }
  } catch (cause: unknown) { if (current === generation) { menus.value = []; routes.value = []; total.value = 0; error.value = cause instanceof Error ? cause.message : '加载失败' } }
  finally { if (current === generation) loading.value = false }
}
function edit(row?: GlobalMenu | GlobalRoute) {
  updating.value = Boolean(row)
  if (kind.value === 'menu') menuForm.value = row ? { ...(row as GlobalMenu), sortNo: Number((row as GlobalMenu).sortNo) } : emptyMenu()
  else routeForm.value = row ? { ...(row as GlobalRoute) } : emptyRoute()
  open.value = true
}
async function save() {
  if (!canWrite.value || saving.value) return
  const row = kind.value === 'menu' ? menuForm.value : routeForm.value
  if (!row.funcId.trim()) { message.warning('请选择有效全局功能'); return }
  saving.value = true
  try { await saveGlobalNavigation(kind.value, updating.value ? 'update' : 'add', row); open.value = false; message.success('导航已保存，请重新登录加载新目录'); menus.value = []; routes.value = [] }
  catch (cause: unknown) { message.error(cause instanceof Error ? cause.message : '保存失败') }
  finally { saving.value = false }
}
async function remove(row: GlobalMenu | GlobalRoute) {
  const id = kind.value === 'menu' ? (row as GlobalMenu).menuId : (row as GlobalRoute).routerId
  if (!canWrite.value || saving.value || !id || row.version == null) return
  saving.value = true
  try { await deleteGlobalNavigation(kind.value, id, row.version); message.success('定义已删除，请重新登录加载新目录'); menus.value = []; routes.value = [] }
  catch (cause: unknown) { message.error(cause instanceof Error ? cause.message : '删除失败') }
  finally { saving.value = false }
}
function changeKind(value: string | number) { kind.value = value === 'menu' ? 'menu' : 'router'; query.pageNum = 1; void load() }
function paginate(value: { current?: number }) { query.pageNum = value.current ?? 1; void load() }
onMounted(load)
onBeforeUnmount(() => { generation++ })
</script>
<template>
  <a-card title="全局菜单与路由" style="margin-top: 20px">
    <template #extra><a-button v-if="canWrite" type="primary" @click="edit()">新增{{ kind === 'menu' ? '菜单' : '路由' }}</a-button></template>
    <a-alert type="info" show-icon message="先创建本地组件对应的路由，再为同一功能绑定叶子菜单。导航不会代替接口授权。" />
    <a-tabs :active-key="kind" @change="changeKind"><a-tab-pane key="router" tab="路由" /><a-tab-pane key="menu" tab="菜单" /></a-tabs>
    <a-form layout="inline" @finish="query.pageNum = 1; load()"><a-form-item label="关键词"><a-input v-model:value="query.keyword" :maxlength="100" allow-clear /></a-form-item><a-button html-type="submit" :loading="loading">查询</a-button></a-form>
    <a-alert v-if="error" type="error" :message="error" />
    <a-table :columns="columns" :data-source="rows" :row-key="kind === 'menu' ? 'menuId' : 'routerId'" :loading="loading" :scroll="{ x: 900 }" :pagination="{ current: query.pageNum, pageSize: query.pageSize, total }" @change="paginate">
      <template #bodyCell="{ column, record }"><template v-if="column.key === 'status'"><a-tag>{{ record.isDisable ? '禁用' : '启用' }}</a-tag></template><template v-else-if="column.key === 'actions'"><a-space v-if="canWrite"><a-button type="link" @click="edit(record)">编辑</a-button><a-popconfirm title="删除该导航？被引用或存在子菜单时将拒绝。" @confirm="remove(record)"><a-button danger type="link" :disabled="saving">删除</a-button></a-popconfirm></a-space></template></template>
    </a-table>
    <a-modal v-model:open="open" :title="(updating ? '编辑' : '新增') + (kind === 'menu' ? '菜单' : '路由')" :confirm-loading="saving" :mask-closable="!saving" @ok="save">
      <a-form v-if="kind === 'router'" layout="vertical">
        <a-form-item label="路由编码" required><a-input v-model:value="routeForm.routerCode" :disabled="updating || saving" :maxlength="100" /></a-form-item>
        <a-form-item label="名称" required><a-input v-model:value="routeForm.routerName" :maxlength="100" /></a-form-item>
        <a-form-item label="全局功能 ID" required><a-input v-model:value="routeForm.funcId" :disabled="updating || saving" :maxlength="32" /></a-form-item>
        <a-form-item label="页面地址" required><a-input v-model:value="routeForm.routerUrl" :disabled="updating || saving" :maxlength="100" placeholder="/members" /></a-form-item>
        <a-form-item label="本地组件目录" required><a-input v-model:value="routeForm.filePath" :disabled="updating || saving" :maxlength="255" placeholder="system/member" /></a-form-item>
        <a-form-item label="模块编码"><a-input v-model:value="routeForm.moduleCode" :disabled="updating || saving" :maxlength="10" /></a-form-item>
        <a-form-item label="层级"><a-input-number v-model:value="routeForm.routerLevel" :disabled="updating || saving" :min="1" :max="20" /></a-form-item>
        <a-form-item label="缓存"><a-radio-group v-model:value="routeForm.isCache" :options="flags" /></a-form-item>
        <a-form-item label="禁用"><a-radio-group v-model:value="routeForm.isDisable" :options="flags" /></a-form-item>
      </a-form>
      <a-form v-else layout="vertical">
        <a-form-item label="菜单编码" required><a-input v-model:value="menuForm.menuCode" :disabled="updating || saving" :maxlength="128" /></a-form-item>
        <a-form-item label="名称" required><a-input v-model:value="menuForm.menuName" :maxlength="40" /></a-form-item>
        <a-form-item label="全局功能 ID" required><a-input v-model:value="menuForm.funcId" :disabled="updating || saving" :maxlength="32" /></a-form-item>
        <a-form-item label="父菜单 ID"><a-input v-model:value="menuForm.parentMenuId" :maxlength="32" allow-clear /></a-form-item>
        <a-form-item label="叶子菜单"><a-radio-group v-model:value="menuForm.isLeaf" :options="flags" :disabled="updating || saving" /></a-form-item>
        <a-form-item v-if="menuForm.isLeaf" label="绑定页面地址" required><a-input v-model:value="menuForm.menuUrl" :disabled="updating || saving" :maxlength="100" placeholder="与路由地址一致" /></a-form-item>
        <a-form-item label="显示顺序"><a-input-number v-model:value="menuForm.sortNo" :min="0" :max="999" /></a-form-item>
        <a-form-item label="显示"><a-radio-group v-model:value="menuForm.isShow" :options="flags" /></a-form-item>
        <a-form-item label="禁用"><a-radio-group v-model:value="menuForm.isDisable" :options="flags" /></a-form-item>
      </a-form>
    </a-modal>
  </a-card>
</template>
