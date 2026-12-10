<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'
import type { BodyMetricVO } from '@/types/responses'
const props = defineProps<{ records: readonly BodyMetricVO[] }>()
const records = computed(() => [...props.records].sort((a, b) => a.recordDate.localeCompare(b.recordDate) || a.id - b.id))
const option = computed(() => ({
  color: ['#4557c8', '#159986', '#b46ba5'],
  tooltip: { trigger: 'axis' },
  legend: { bottom: 0, type: 'scroll' },
  grid: { left: 12, right: 12, top: 23, bottom: 35, outerBoundsMode: 'same' },
  xAxis: { type: 'category', data: records.value.map(item => item.recordDate) },
  yAxis: { type: 'value', scale: true, splitLine: { lineStyle: { color: '#e8eef7' } } },
  series: [
    { name: '体重（kg）', type: 'line', data: records.value.map(item => item.weightKg) },
    { name: 'BMI', type: 'line', data: records.value.map(item => item.bmi) },
    { name: '体脂率（%）', type: 'line', data: records.value.map(item => item.bodyFatRate) },
  ],
}))
</script>
<template>
  <ChartCanvas v-if="records.length" :option="option" label="体重、BMI 与体脂率变化趋势" />
  <el-empty v-else :image-size="60" description="暂无体测趋势数据" />
</template>
