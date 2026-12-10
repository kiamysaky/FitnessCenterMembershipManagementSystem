<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'
const props = defineProps<{ label: string; data: { name: string; value: number }[]; unit: string }>()
const rows = computed(() => props.data.slice(0, 8).reverse())
const option = computed(() => ({
  tooltip: { trigger: 'axis', valueFormatter: (value: unknown) => String(value) + props.unit },
  grid: { left: 5, right: 28, top: 8, bottom: 12, outerBoundsMode: 'same' },
  xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#e8eef7' } } },
  yAxis: { type: 'category', data: rows.value.map(item => item.name), axisTick: { show: false },
    axisLabel: { width: 86, overflow: 'truncate' } },
  series: [{ type: 'bar', name: props.label, data: rows.value.map(item => item.value),
    barMaxWidth: 20, itemStyle: { color: '#159986', borderRadius: [0, 5, 5, 0] } }],
}))
</script>
<template>
  <ChartCanvas v-if="data.length" :option="option" :label="label" />
  <el-empty v-else :image-size="60" description="暂无排行数据" />
</template>
