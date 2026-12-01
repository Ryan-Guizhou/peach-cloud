<script setup lang="ts">
import CrudPage from '../../../components/admin/CrudPage.vue'
</script>

<template>
  <CrudPage
    title="成员目录"
    description="仅展示当前机构内已授权的成员及脱敏工作联系方式，不展示账号的个人联系方式。"
    row-key="userId"
    permission-prefix="user"
    :endpoint="{ pageList: '/auth/user/pageList', idField: 'userId' }"
    :columns="[
      { title: '用户ID', dataIndex: 'userId', width: 180 },
      { title: '用户名称', dataIndex: 'userName' },
      { title: '工作手机号', dataIndex: 'mobilePhone' },
      { title: '工作邮箱', dataIndex: 'email' },
      { title: '成员类型', dataIndex: 'memberType' },
      { title: '成员状态', dataIndex: 'memberStatus' },
    ]"
    :fields="[
      { label: '用户ID', name: 'userId' },
      { label: '用户名称', name: 'userName', required: true },
      { label: '工作手机号', name: 'mobilePhone' },
      { label: '工作邮箱', name: 'email' },
      { label: '成员类型', name: 'memberType' },
      { label: '成员状态', name: 'memberStatus' },
    ]"
  />
</template>
