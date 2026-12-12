<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'

const props = defineProps<{ label: string; data: { name: string; value: number }[]; unit: string }>()
const rows = computed(() => props.data.slice(0, 8).reverse())
const option = computed(() => ({
  tooltip: { trigger: 'axis', valueFormatter: (value: unknown) => String(value) + props.unit },
  grid: { left: 4, right: 18, top: 6, bottom: 8, outerBoundsMode: 'same' },
  xAxis: { type: 'value', minInterval: 1 },
  yAxis: { type: 'category', data: rows.value.map(item => item.name), axisLabel: { width: 86, overflow: 'truncate' } },
  series: [{ type: 'bar', name: props.label, data: rows.value.map(item => item.value), barMaxWidth: 20,
    itemStyle: { borderRadius: 12 } }],
}))
</script>
<template>
  <ChartCanvas v-if="data.length" :option="option" :label="label" accent />
  <el-empty v-else :image-size="60" description="暂无排行数据" />
</template>
