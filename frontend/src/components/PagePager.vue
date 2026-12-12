<script setup lang="ts">
defineProps<{ total: number; pageSize: number }>()
const page = defineModel<number>({ required: true })
</script>
<template>
  <nav v-if="total > 0" aria-label="记录分页" class="pagination">
    <span>共 {{ total }} 条<small> · 第 {{ page }} 页</small></span>
    <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total"
      :pager-count="5" layout="prev, pager, next" background />
  </nav>
</template>
<style scoped>
.pagination { margin-top: 16px; display: flex; align-items: center; flex-wrap: wrap; gap: 8px; justify-content: space-between; container-type: inline-size }
span { color: var(--muted); font: var(--md-sys-typescale-body-medium) }
.el-pagination { max-width: 100%; overflow: auto; margin-left: auto }
small { display: none; font: inherit }
@container (width < 400px) {
  .el-pagination :deep(.el-pager) { display: none }
  small { display: inline }
}
</style>
