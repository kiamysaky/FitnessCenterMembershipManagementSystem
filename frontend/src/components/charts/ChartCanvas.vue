<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { init, use, type EChartsType, type EChartsCoreOption } from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
const props = defineProps<{ option: EChartsCoreOption; label: string }>()
const container = ref<HTMLDivElement>()
let chart: EChartsType | undefined
let observer: ResizeObserver | undefined
function draw() {
  const element = container.value
  if (!element?.clientWidth || !element.clientHeight) return
  if (!chart) chart = init(element, undefined, { renderer: 'canvas' })
  chart.setOption(props.option, { notMerge: true })
}
onMounted(() => {
  if (!container.value) return
  observer = new ResizeObserver(() => chart ? chart.resize() : draw())
  observer.observe(container.value)
  draw()
})
watch(() => props.option, draw)
onUnmounted(() => {
  observer?.disconnect()
  chart?.dispose()
})
</script>
<template><div ref="container" class="chart" role="img" :aria-label="label"></div></template>
