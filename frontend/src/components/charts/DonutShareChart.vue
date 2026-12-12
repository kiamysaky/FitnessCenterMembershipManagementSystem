<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'
const props = defineProps<{ data: { name: string; value: number }[] }>()
const total = computed(() => props.data.reduce((sum, item) => sum + item.value, 0))
const option = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}：{c} 张（{d}%）' },
  legend: { bottom: 0, type: 'scroll', icon: 'circle', itemWidth: 10, itemHeight: 10 },
  series: [{ type: 'pie', radius: ['52%', '78%'], center: ['50%', '44%'], data: props.data,
    label: { show: false }, itemStyle: { borderWidth: 3, borderRadius: 7 } }],
}))
</script>
<template>
  <div v-if="total > 0" class="donut">
    <ChartCanvas :option="option" label="会员卡种占比" />
    <span><strong>{{ total }}</strong>会员卡</span>
  </div>
  <el-empty v-else :image-size="60" description="暂无会员卡数据" />
</template>
<style scoped>
.donut { position: relative }
span { position: absolute; inset: 44% auto auto 50%; transform: translate(-50%, -50%); text-align: center; color: var(--muted); font: var(--md-sys-typescale-label-medium); pointer-events: none }
strong { display: block; color: var(--ink); font: var(--md-sys-typescale-headline-medium-emphasized) }
</style>
