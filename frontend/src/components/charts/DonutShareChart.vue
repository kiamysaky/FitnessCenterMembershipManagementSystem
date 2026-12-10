<script setup lang="ts">
import { computed } from 'vue'
import ChartCanvas from './ChartCanvas.vue'
const props = defineProps<{ data: { name: string; value: number }[] }>()
const option = computed(() => ({
  color: ['#4557c8', '#159986', '#7b69cf', '#e2a047', '#528dbe', '#d47e83'],
  tooltip: { trigger: 'item', formatter: '{b}：{c} 张（{d}%）' },
  legend: { bottom: 0, type: 'scroll', itemWidth: 10, itemHeight: 10 },
  series: [{ type: 'pie', radius: ['48%', '73%'], center: ['50%', '46%'], data: props.data,
    label: { show: false }, itemStyle: { borderWidth: 3, borderColor: '#fff', borderRadius: 5 } }],
}))
</script>
<template>
  <ChartCanvas v-if="data.some(item => item.value > 0)" :option="option" label="会员卡种占比" />
  <el-empty v-else :image-size="60" description="暂无会员卡数据" />
</template>
