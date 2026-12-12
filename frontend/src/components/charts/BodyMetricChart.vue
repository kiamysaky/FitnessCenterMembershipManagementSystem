<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'
import type { BodyMetricVO } from '@/types/responses'

const props = defineProps<{ records: readonly BodyMetricVO[] }>()
const records = computed(() => [...props.records].sort((a, b) => a.recordDate.localeCompare(b.recordDate) || a.id - b.id))
const metrics = [['体重（kg）', 'weightKg'], ['BMI', 'bmi'], ['体脂率（%）', 'bodyFatRate']] as const
const option = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { bottom: 0, type: 'scroll', icon: 'circle', itemWidth: 10 },
  grid: { left: 6, right: 12, top: 20, bottom: 40, outerBoundsMode: 'same' },
  xAxis: { type: 'category', data: records.value.map(item => item.recordDate) },
  yAxis: { type: 'value', scale: true },
  series: metrics.map(([name, key]) => ({
    name, type: 'line', smooth: .28, symbol: 'circle', symbolSize: 7, lineStyle: { width: 3 },
    data: records.value.map(item => item[key]),
  })),
}))
</script>
<template>
  <ChartCanvas v-if="records.length" :option="option" label="体重、BMI 与体脂率变化趋势" />
  <el-empty v-else :image-size="60" description="暂无体测趋势数据" />
</template>
