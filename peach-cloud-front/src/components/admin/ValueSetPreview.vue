<script setup lang="ts">
import { useLocale } from '../../composables/useLocale'
import { useValueSet } from '../../composables/useValueSet'

const props = defineProps<{ code: string }>()
const emit = defineEmits<{ close: [] }>()
const { t } = useLocale()
const { options, loading, error, keyword, total, pageNum, load } = useValueSet(props.code)

function changePage(page: number) {
  pageNum.value = page
  void load()
}
</script>

<template>
  <a-modal open :title="t('预览选项') + ' · ' + code" :footer="null" @cancel="emit('close')">
    <a-input-search allow-clear :placeholder="t('查询')" @search="(value: string) => keyword = value.trim()" />
    <a-alert v-if="error" type="error" :message="error" show-icon />
    <a-table v-else size="small" row-key="value" :data-source="options" :loading="loading"
      :columns="[{ title: t('项编码'), dataIndex: 'value' }, { title: t('项值'), dataIndex: 'label' }]"
      :scroll="{ y: 360 }" :pagination="false" />
    <a-pagination v-if="total > 100" :current="pageNum" :total="total" :page-size="100"
      :show-size-changer="false" @change="changePage" />
  </a-modal>
</template>
