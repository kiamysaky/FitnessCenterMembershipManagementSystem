<script lang="ts">
export interface Column<T> {
  key: Extract<keyof T, string>
  label: string
  width?: number
  tags?: Record<string, string>
  format?: (row: T) => string | number
}
</script>

<script setup lang="ts" generic="T extends object">
defineProps<{
  rows: readonly T[]
  columns: readonly Column<T>[]
  loading?: boolean
  failed?: boolean
  actionWidth?: number
  emptyText?: string
}>()

function tagType(value: unknown) {
  if (['ACTIVE', 'SUCCESS', 'ON_SALE', 'CHECKED_IN', 'COMPLETED', 'PUBLISHED', 'IN_GYM', 'CONFIRMED', 'REPLIED'].includes(String(value))) return 'success'
  if (['FROZEN', 'WAITLISTED', 'PENDING', 'EXPIRED', 'DEPLETED'].includes(String(value))) return 'warning'
  if (['CANCELLED', 'LOST', 'DISABLED', 'NO_SHOW', 'REFUNDED'].includes(String(value))) return 'danger'
  return 'info'
}
</script>

<template>
  <el-alert v-if="failed" title="加载失败，请刷新或重新查询" type="error" :closable="false" show-icon />
  <el-table v-loading="loading" :data="Array.from(rows)" :empty-text="emptyText || '暂无记录'" class="business-table">
    <el-table-column v-for="column in columns" :key="column.key" :label="column.label"
      :min-width="column.width || 108" show-overflow-tooltip>
      <template #default="{ row }: { row: T }">
        <el-tag v-if="column.tags" :type="tagType(row[column.key])" effect="light">
          {{ column.tags[String(row[column.key])] ?? row[column.key] ?? '—' }}
        </el-tag>
        <span v-else>{{ column.format ? column.format(row) : (row[column.key] ?? '—') }}</span>
      </template>
    </el-table-column>
    <el-table-column v-if="$slots.actions" label="操作" :min-width="actionWidth || 140">
      <template #default="{ row }: { row: T }"><slot name="actions" :row="row" /></template>
    </el-table-column>
  </el-table>
</template>
