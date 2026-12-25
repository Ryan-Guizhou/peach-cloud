<script setup lang="ts">
import CrudPage from '../../../components/admin/CrudPage.vue'
import { useValueSet } from '../../../composables/useValueSet'
import { useAuthStore } from '../../../stores/auth'

const auth = useAuthStore()
function organizationName(id: unknown) {
  if (!id) return '未设置'
  const name = auth.loginInfo?.userOrgList?.find(org => org.orgId === id)?.orgName
  return name || (id === auth.session?.orgId && auth.session?.orgName) || '不可见或已停用'
}
const { options: statuses, error: statusError } = useValueSet('AUTH_STATUS_OPTIONS')
</script>

<template>
  <CrudPage
    title="用户管理"
    description="维护当前机构用户，创建后在角色管理中为用户分配权限。"
    row-key="userId"
    permission-prefix="user"
    :endpoint="{ pageList: '/auth/user/pageList', selectById: '/auth/user/selectById', add: '/auth/user/add', update: '/auth/user/update', delById: '/auth/user/delById', idField: 'userId' }"
    :columns="[
      { title: '用户ID', dataIndex: 'userId', width: 180 },
      { title: '账号', dataIndex: 'userCode' },
      { title: '用户名称', dataIndex: 'userName' },
      { title: '手机号', dataIndex: 'mobilePhone' },
      { title: '邮箱', dataIndex: 'email' },
      { title: '状态', dataIndex: 'status' },
      { title: '默认机构', dataIndex: 'defaultOrgId', format: organizationName },
    ]"
    :fields="[
      { label: '用户ID', name: 'userId', generated: true },
      { label: '登录账号', name: 'userCode', required: true, createOnly: true },
      { label: '初始密码', name: 'password', type: 'password', required: true, createOnly: true },
      { label: '用户名称', name: 'userName', required: true },
      { label: '手机号', name: 'mobilePhone' },
      { label: '邮箱', name: 'email' },
      { label: '状态', name: 'status', type: 'select', options: statuses, optionError: statusError, aliases: { '1': 'ENABLE', '0': 'DISABLE' } },
    ]"
  />
</template>
