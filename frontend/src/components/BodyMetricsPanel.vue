<script setup lang="ts">
import { computed, watch } from 'vue'
import M3LoadingIndicator from './m3/M3LoadingIndicator.vue'
import { membersApi } from '@/api/members'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PagePager from '@/components/PagePager.vue'
import BodyMetricChart from '@/components/charts/BodyMetricChart.vue'
import type { BodyMetricRequest } from '@/types/requests'
import type { BodyMetricVO } from '@/types/responses'
import { today } from '@/utils/format'
import { openForm } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

const props = defineProps<{ memberId: number; editable?: boolean }>()
const { data, loading, failed, reload } = useQuery(() => membersApi.metrics(props.memberId))
const records = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(records)
watch(() => props.memberId, () => { page.value = 1; void reload() })
const columns: Column<BodyMetricVO>[] = [
  { key: 'recordDate', label: '记录日期' }, { key: 'heightCm', label: '身高（cm）' },
  { key: 'weightKg', label: '体重（kg）' }, { key: 'bmi', label: 'BMI' },
  { key: 'bodyFatRate', label: '体脂率（%）' }, { key: 'muscleMassKg', label: '肌肉量（kg）' },
  { key: 'basalMetabolism', label: '基础代谢（kcal）', width: 125 }, { key: 'remark', label: '备注', width: 130 },
]

function addMetric() {
  openForm<BodyMetricRequest>({
    title: '录入体测记录', initial: { recordDate: today() },
    fields: [
      { name: 'recordDate', label: '体测日期', type: 'date', required: true, latest: today() },
      { name: 'heightCm', label: '身高（cm）', type: 'number', required: true, min: 30, max: 300, precision: 2 },
      { name: 'weightKg', label: '体重（kg）', type: 'number', required: true, min: 1, max: 500, precision: 2 },
      { name: 'bodyFatRate', label: '体脂率（%）', type: 'number', min: 0, max: 100, precision: 2 },
      { name: 'muscleMassKg', label: '肌肉量（kg）', type: 'number', min: 0, precision: 2 },
      { name: 'basalMetabolism', label: '基础代谢（kcal）', type: 'number', min: 1, precision: 0 },
      { name: 'remark', label: '备注', type: 'textarea', maxLength: 500 },
    ],
    async submit(body) {
      await membersApi.addMetric(props.memberId, body)
      await reload()
    },
  })
}
</script>
<template>
  <section class="section-card" :aria-busy="loading">
    <div class="split"><h2 class="section-title">体测趋势</h2><el-button v-if="editable" type="primary" @click="addMetric">录入体测</el-button></div>
    <M3LoadingIndicator v-if="loading" class="load-center" contained />
    <template v-else-if="!failed">
      <slot v-if="records.length" name="summary" :latest="records[records.length - 1]" />
      <BodyMetricChart :records="records" />
    </template>
  </section>
  <section class="section-card">
    <h2 class="section-title">历史体测 <el-tag v-if="!loading && !failed">{{ records.length }} 条</el-tag></h2>
    <DataTable :rows="visible" :columns="columns" :failed="failed" :loading="loading" />
    <PagePager v-model="page" :total="records.length" :page-size="pageSize" />
  </section>
</template>
