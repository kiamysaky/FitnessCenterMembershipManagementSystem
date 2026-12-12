<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'
import type { DashboardTrendVO } from '@/types/responses'

// 兼容看板传入的第二条趋势线颜色，用当前主题的第三色表示。
const props = defineProps<{ label: string; trend: DashboardTrendVO; unit?: string; color?: string }>()
const option = computed(() => ({
  tooltip: { trigger: 'axis', valueFormatter: (value: unknown) => String(value) + (props.unit ?? '') },
  grid: { left: 4, right: 16, top: 16, bottom: 8, outerBoundsMode: 'same' },
  xAxis: { type: 'category', data: props.trend.labels, boundaryGap: false },
  yAxis: { type: 'value', minInterval: props.unit === ' 人' ? 1 : undefined },
  series: [{ type: 'line', name: props.label, smooth: .32, symbol: 'circle', symbolSize: 8,
    lineStyle: { width: 3.5, cap: 'round' }, areaStyle: { opacity: .1 }, data: props.trend.data }],
}))
</script>
<template><ChartCanvas :option="option" :accent="!!color" :label="label" /></template>
