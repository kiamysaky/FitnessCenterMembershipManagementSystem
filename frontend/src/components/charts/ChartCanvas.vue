<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import { init, use, type EChartsType, type EChartsCoreOption } from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { useThemeStore } from '@/stores/theme'
import { reducedMotion } from '@/utils/m3Spring'

use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
// 共享图表仅使用一对直角坐标轴、单个图例和数组形式的系列。
interface Axis extends EChartsCoreOption {
  type: string
  axisLabel?: object
}
interface ChartOption extends EChartsCoreOption {
  xAxis?: Axis
  yAxis?: Axis
  tooltip?: object
  legend?: object
  series: (EChartsCoreOption & { type: string; itemStyle?: object })[]
}
const props = defineProps<{ option: ChartOption; label: string; accent?: boolean }>()
const container = ref<HTMLDivElement>()
const theme = useThemeStore()
const motion = reducedMotion()
let chart: EChartsType | undefined
let observer: ResizeObserver | undefined
let attributes: MutationObserver | undefined
let frame = 0
let dirty = true

// 通过浏览器解析 hsl、calc 等 CSS 颜色，交给 ECharts 的均为可插值的 RGB 色值。
const colors = document.createElement('canvas').getContext('2d')!
function themedOption() {
  const style = getComputedStyle(document.documentElement)
  function resolve(value: string) {
    colors.fillStyle = value.trim()
    return colors.fillStyle
  }
  const token = (name: string) => resolve(style.getPropertyValue('--md-sys-color-' + name))
  const primary = token('primary')
  const tertiary = token('tertiary')
  const ink = token('on-surface')
  const muted = token('on-surface-variant')
  const line = token('outline-variant')
  const panel = resolve(style.getPropertyValue('--panel'))
  const hue = Number(style.getPropertyValue('--seed-h'))
  const dark = document.documentElement.dataset.theme === 'dark'
  const palette = [primary, tertiary, ...[-60, 145, -120, 32].map(offset =>
    resolve('hsl(' + (hue + offset) + ' 60% ' + (dark ? '70%' : '44%') + ')'))]
  const option = props.option
  function axis(base: Axis) {
    return {
      ...base, axisLabel: { color: muted, hideOverlap: true, ...base.axisLabel },
      axisTick: { show: false }, axisLine: { lineStyle: { color: line } },
      splitLine: { show: base.type === 'value', lineStyle: { color: line, type: 'dashed', opacity: .65 } },
    }
  }
  return {
    ...option,
    color: props.accent ? [tertiary, ...palette] : palette,
    textStyle: { color: ink, fontFamily: style.fontFamily },
    animation: !motion.matches,
    animationDuration: 420,
    animationDurationUpdate: 0,
    tooltip: {
      ...option.tooltip, confine: true, backgroundColor: panel, borderColor: line,
      textStyle: { color: ink }, extraCssText: 'border-radius:16px;box-shadow:none',
      axisPointer: { lineStyle: { color: muted } },
    },
    ...(option.legend && { legend: { ...option.legend, textStyle: { color: ink }, pageTextStyle: { color: ink },
      pageIconColor: primary, inactiveColor: muted } }),
    ...(option.xAxis && option.yAxis && { xAxis: axis(option.xAxis), yAxis: axis(option.yAxis) }),
    series: option.series.map(series => series.type === 'pie'
      ? { ...series, itemStyle: { ...series.itemStyle, borderColor: panel } } : series),
  }
}

// 隐藏的懒加载标签页保留待更新标志，恢复布局时应用最新主题。
function render() {
  frame = 0
  const el = container.value
  if (!el?.clientWidth || !el.clientHeight) return
  if (!chart) chart = init(el, undefined, { renderer: 'canvas' })
  else if (el.clientWidth !== chart.getWidth() || el.clientHeight !== chart.getHeight()) chart.resize()
  if (!dirty) return
  chart.setOption(themedOption(), { replaceMerge: ['series'] })
  dirty = false
}

function schedule() {
  if (!frame) frame = requestAnimationFrame(render)
}
function redraw() {
  dirty = true
  schedule()
}

watch([() => props.option, () => props.accent, () => theme.seedHue, () => theme.dark], redraw, { flush: 'post' })
onMounted(() => {
  // 兼容宿主直接覆盖根节点主题令牌，同帧的 Pinia 通知由 schedule 合并。
  attributes = new MutationObserver(redraw)
  attributes.observe(document.documentElement, { attributes: true, attributeFilter: ['style', 'data-theme'] })
  observer = new ResizeObserver(schedule)
  observer.observe(container.value!)
  motion.addEventListener('change', redraw)
  schedule()
})
onBeforeUnmount(() => {
  cancelAnimationFrame(frame)
  motion.removeEventListener('change', redraw)
  attributes?.disconnect()
  observer?.disconnect()
  chart?.dispose()
  chart = undefined
})
</script>
<template><div ref="container" class="chart" role="img" :aria-label="label"></div></template>
<style scoped>
.chart { width: 100%; height: 242px; min-width: 0 }
</style>
