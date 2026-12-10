<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'
import type { DashboardTrendVO } from '@/types/responses'
const props = defineProps<{ label: string; trend: DashboardTrendVO; unit?: string; color?: string }>()
const option = computed(() => ({
  color: [props.color ?? '#4557c8'],
  tooltip: { trigger: 'axis', valueFormatter: (value: unknown) => String(value) + (props.unit ?? '') },
  grid: { left: 12, right: 18, top: 20, bottom: 12, outerBoundsMode: 'same' },
  xAxis: { type: 'category', data: props.trend.labels, axisTick: { show: false } },
  yAxis: { type: 'value', minInterval: props.unit === ' 人' ? 1 : undefined, splitLine: { lineStyle: { color: '#e8eef7' } } },
  series: [{ type: 'line', name: props.label, smooth: true, symbolSize: 7, areaStyle: { opacity: .12 }, data: props.trend.data }],
}))
</script>
<template><ChartCanvas :option="option" :label="label" /></template>
