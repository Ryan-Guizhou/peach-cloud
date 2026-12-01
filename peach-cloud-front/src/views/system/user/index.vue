<script setup lang="ts">
import CrudPage from '../../../components/admin/CrudPage.vue'
</script>

<template>
  <CrudPage
    title="用户管理"
    description="查看当前机构的有效成员及脱敏账号资料。"
    row-key="userId"
    permission-prefix="user"
    :endpoint="{ pageList: '/auth/user/pageList', idField: 'userId' }"
    :columns="[
      { title: '用户ID', dataIndex: 'userId', width: 180 },
      { title: '用户名称', dataIndex: 'userName' },
      { title: '手机号', dataIndex: 'mobilePhone' },
      { title: '邮箱', dataIndex: 'email' },
      { title: '默认机构', dataIndex: 'defaultOrgId' },
    ]"
    :fields="[
      { label: '用户ID', name: 'userId' },
      { label: '用户名称', name: 'userName', required: true },
      { label: '手机号', name: 'mobilePhone' },
      { label: '邮箱', name: 'email' },
      { label: '默认机构ID', name: 'defaultOrgId' },
    ]"
  />
</template>
