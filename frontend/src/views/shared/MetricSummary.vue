<script setup lang="ts">
import { DataAnalysis, Histogram, Odometer } from '@element-plus/icons-vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import type { BodyMetricVO } from '@/types/responses'

defineProps<{ latest: BodyMetricVO }>()
const metrics = [
  { key: 'bmi', label: 'BMI', unit: '', shape: 'Cookie12Sided', variant: 'primary', icon: DataAnalysis },
  { key: 'weightKg', label: '体重', unit: 'kg', shape: 'Gem', variant: 'tertiary', icon: Odometer },
  { key: 'bodyFatRate', label: '体脂率', unit: '%', shape: 'Clover4Leaf', variant: 'tonal', icon: Histogram },
] as const
</script>

<template>
  <div class="summary">
    <div class="split">
      <span class="eyebrow">最近体测 · {{ latest.recordDate }}</span>
      <span class="office-meta">身高 {{ latest.heightCm }} cm</span>
    </div>
    <div class="metrics">
      <article v-for="metric in metrics" :key="metric.key" class="office-label">
        <M3ShapeBadge :shape="metric.shape" :variant="metric.variant" :size="64" aria-hidden="true">
          <component :is="metric.icon" />
        </M3ShapeBadge>
        <div>
          <span>{{ metric.label }}</span>
          <div class="value"><strong>{{ latest[metric.key] ?? '—' }}</strong> {{ latest[metric.key] == null ? '' : metric.unit }}</div>
        </div>
      </article>
    </div>
  </div>
</template>

<style scoped>
.summary { container-type: inline-size; margin-bottom: 14px }
.metrics { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-top: 12px }
article {
  padding: clamp(12px, 2cqi, 24px);
  border-radius: 28px;
  background: var(--md-sys-color-surface-container-low);
  color: var(--muted);
  font: var(--md-sys-typescale-label-large-emphasized);
}
article:first-child { background: var(--md-sys-color-primary-container); color: var(--md-sys-color-on-primary-container) }
.value { color: var(--ink); font-variant-numeric: tabular-nums }
strong { font: var(--md-sys-typescale-display-medium-emphasized); font-size: clamp(28px, 4cqi, 45px); line-height: 1.2; letter-spacing: -.035em }
@container (width < 700px) {
  .metrics { grid-template-columns: 1fr; gap: 6px }
  article { padding: 6px 14px 6px 6px }
  article > div { flex: 1; display: flex; align-items: center; justify-content: space-between; gap: 8px; flex-wrap: wrap }
}
</style>
