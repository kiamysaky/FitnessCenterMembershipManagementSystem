<script setup lang="ts">
defineProps<{ total: number; pageSize: number }>()
const page = defineModel<number>({ required: true })
</script>
<template>
  <div v-if="total > 0" class="pagination">
    <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total"
      :pager-count="5" layout="total, prev, pager, next" background />
  </div>
</template>
