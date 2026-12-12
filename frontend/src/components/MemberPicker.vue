<script setup lang="ts">
import { ref, onBeforeUnmount } from 'vue'
import M3ShapeBadge from './m3/M3ShapeBadge.vue'
import M3LoadingIndicator from './m3/M3LoadingIndicator.vue'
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
  <el-select aria-label="选择会员" no-data-text="暂无匹配会员" :model-value="value" filterable remote clearable :loading="loading"
    @update:model-value="value = typeof $event === 'number' ? $event : undefined"
    :remote-method="(keyword: string) => search(keyword, activeOnly)"
    :placeholder="placeholder || '姓名 / 会员编号 / 手机号'"
    @visible-change="(show: boolean) => show && rows.length === 0 && search('', activeOnly)">
    <template #loading><M3LoadingIndicator class="load-center" :size="32" /></template>
    <el-option v-for="row in rows" :key="row.id" :value="row.id" :label="row.realName + ' · ' + row.memberNo">
      <span class="member-option">
        <M3ShapeBadge shape="Cookie6Sided" :size="32" aria-hidden="true">{{ row.realName.slice(0, 1) }}</M3ShapeBadge>
        <span>{{ row.realName }}</span><small>{{ row.memberNo }}</small>
      </span>
    </el-option>
  </el-select>
</template>
<style scoped>
.member-option { display: flex; align-items: center; gap: 8px }
.member-option > span:nth-child(2) { overflow: hidden; text-overflow: ellipsis }
small { color: var(--muted); margin-left: auto }
</style>
