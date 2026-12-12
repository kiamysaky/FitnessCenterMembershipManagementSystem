<script setup lang="ts">
import { computed } from 'vue'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PagePager from '@/components/PagePager.vue'
import { cardAlertTypes, cardTypes } from '@/types/enums'
import type { CardAlertVO } from '@/types/responses'
import { money } from '@/utils/format'
import { useLocalPage } from '@/utils/query'

const props = defineProps<{ rows: readonly CardAlertVO[]; loading?: boolean; failed?: boolean; compact?: boolean; showMember?: boolean }>()
const columns = computed<Column<CardAlertVO>[]>(() => [
  { key: 'cardNo', label: '卡号', width: 134 },
  ...(props.showMember ? [{ key: 'memberId', label: '会员 ID', width: 75 } as const] : []),
  { key: 'cardType', label: '卡型', format: row => cardTypes[row.cardType], width: 80 },
  { key: 'alertTypes', label: '预警', width: 125 },
  ...(props.compact ? [] : [
    { key: 'endDate', label: '到期日期' },
    { key: 'remainingDays', label: '剩余天数' },
    { key: 'remainingTimes', label: '余次' },
    { key: 'balance', label: '余额', format: (row: CardAlertVO) => money(row.balance) },
  ] as const),
])
const { page, pageSize, visible } = useLocalPage(computed(() => props.rows), 8)
</script>
<template>
  <DataTable :rows="visible" :columns="columns" :loading="loading" :failed="failed" empty-text="暂无会员卡预警">
    <template #cell="{ row, column }">
      <div v-if="column.key === 'alertTypes'" class="alerts">
        <el-tag v-for="type in row.alertTypes" :key="type" type="warning" size="small">{{ cardAlertTypes[type] }}</el-tag>
      </div>
      <strong v-else-if="column.key === 'cardNo'">{{ row.cardNo }}</strong>
      <span v-else>{{ column.format ? column.format(row) : (row[column.key] ?? '—') }}</span>
    </template>
  </DataTable>
  <PagePager v-if="!compact" v-model="page" :total="rows.length" :page-size="pageSize" />
</template>
<style scoped>
.alerts { display: flex; gap: 4px; flex-wrap: wrap }
strong { font-variant-numeric: tabular-nums }
</style>
