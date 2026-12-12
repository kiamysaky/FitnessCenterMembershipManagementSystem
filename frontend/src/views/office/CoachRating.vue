<script setup lang="ts">
import { StarFilled } from '@element-plus/icons-vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'

defineProps<{ score: number; compact?: boolean }>()
</script>

<template>
  <div class="office-label rating">
    <M3ShapeBadge :shape="score >= 4.5 ? 'Sunny' : 'Cookie9Sided'" :size="compact ? 34 : 52"
      :variant="score > 0 ? 'warning' : 'surface'" aria-hidden="true"><StarFilled /></M3ShapeBadge>
    <span v-if="score > 0"><strong :class="{ large: !compact }">{{ score }}</strong> 星</span>
    <span v-else class="muted">暂无评分</span>
  </div>
</template>

<style scoped>
.rating { font: var(--md-sys-typescale-label-medium-emphasized); white-space: nowrap }
strong { font: var(--md-sys-typescale-title-medium-emphasized); font-variant-numeric: tabular-nums }
strong.large { font: var(--md-sys-typescale-headline-small-emphasized) }
</style>
