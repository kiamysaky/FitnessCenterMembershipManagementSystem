<script setup lang="ts">
import { ref, onBeforeUnmount } from 'vue'
import { membersApi } from '@/api/members'
import type { MemberVO } from '@/types/responses'

defineProps<{ activeOnly?: boolean; placeholder?: string }>()
const value = defineModel<number | undefined>()
const rows = ref<MemberVO[]>([])
const loading = ref(false)
let generation = 0

async function search(keyword = '', activeOnly = false) {
  const current = ++generation
  loading.value = true
  try {
    const page = await membersApi.list({ keyword: keyword.trim() || undefined, status: activeOnly ? 'ACTIVE' : undefined, pageSize: 30 })
    if (current === generation) rows.value = page.records
  } catch {
    if (current === generation) rows.value = []
  } finally {
    if (current === generation) loading.value = false
  }
}

onBeforeUnmount(() => { generation++ })
</script>

<template>
  <el-select :model-value="value" filterable remote clearable :loading="loading"
    @update:model-value="value = typeof $event === 'number' ? $event : undefined"
    :remote-method="(keyword: string) => search(keyword, activeOnly)"
    :placeholder="placeholder || '姓名 / 会员编号 / 手机号'"
    @visible-change="(show: boolean) => show && rows.length === 0 && search('', activeOnly)">
    <el-option v-for="row in rows" :key="row.id" :value="row.id" :label="row.realName + ' · ' + row.memberNo" />
  </el-select>
</template>
