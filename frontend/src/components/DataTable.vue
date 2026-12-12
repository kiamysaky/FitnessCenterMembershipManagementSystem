<script lang="ts">
export interface Column<T> {
  key: Extract<keyof T, string>
  label: string
  width?: number
  custom?: boolean
  tags?: Record<string, string>
  format?: (row: T) => string | number
}
</script>

<script setup lang="ts" generic="T extends object">
import { computed } from 'vue'
import M3LoadingIndicator from './m3/M3LoadingIndicator.vue'

const props = defineProps<{
  rows: readonly T[]
  columns: readonly Column<T>[]
  loading?: boolean
  failed?: boolean
  actionWidth?: number
  emptyText?: string
}>()

const records = computed(() => Array.from(props.rows))

function tagType(value: unknown) {
  if (['ACTIVE', 'SUCCESS', 'ON_SALE', 'CHECKED_IN', 'COMPLETED', 'PUBLISHED', 'IN_GYM', 'CONFIRMED', 'REPLIED'].includes(String(value))) return 'success'
  if (['FROZEN', 'WAITLISTED', 'PENDING', 'EXPIRED', 'DEPLETED'].includes(String(value))) return 'warning'
  if (['CANCELLED', 'LOST', 'DISABLED', 'NO_SHOW', 'REFUNDED'].includes(String(value))) return 'danger'
  return 'info'
}
</script>

<template>
  <el-alert v-if="failed" title="加载失败，请刷新或重新查询" type="error" :closable="false" show-icon />
  <div v-else class="table-shell" :aria-busy="loading">
    <div v-if="loading" class="loading-mask"><M3LoadingIndicator contained /></div>
    <el-table :data="records" scrollbar-always-on :inert="loading" class="business-table">
      <template #empty><span v-if="!loading">{{ emptyText || '暂无记录' }}</span></template>
      <el-table-column v-for="column in columns" :key="column.key" :label="column.label"
        :min-width="column.width || 108" show-overflow-tooltip>
        <template #default="{ row }: { row: T }">
          <slot v-if="column.custom && $slots.custom" name="custom" :row="row" :column="column" />
          <slot v-else-if="$slots.cell" name="cell" :row="row" :column="column" />
          <el-tag v-else-if="column.tags" :type="tagType(row[column.key])" effect="light">
            {{ column.tags[String(row[column.key])] ?? row[column.key] ?? '—' }}
          </el-tag>
          <span v-else>{{ column.format ? column.format(row) : (row[column.key] ?? '—') }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="$slots.actions" label="操作" :min-width="actionWidth || 140">
        <template #default="{ row }: { row: T }"><slot name="actions" :row="row" /></template>
      </el-table-column>
    </el-table>
  </div>
</template>
<style scoped>
.table-shell { position: relative; overflow: hidden; border-radius: 24px }
.loading-mask { position: absolute; inset: 0; z-index: 5; display: grid; place-items: center; background: var(--el-mask-color) }
</style>
