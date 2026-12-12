<script setup lang="ts">
import { computed } from 'vue'
import { User, Star, Wallet, Warning, TrendCharts, Calendar, Timer, Location } from '@element-plus/icons-vue'
import M3ShapeBadge from './m3/M3ShapeBadge.vue'

const props = defineProps<{ items: readonly { label: string; value: string | number }[] }>()
const badges = [
  { pattern: /预警/, shape: 'Slanted', icon: Warning, variant: 'warning' },
  { pattern: /营收/, shape: 'Cookie9Sided', icon: Wallet, variant: 'primary' },
  { pattern: /评分/, shape: 'Sunny', icon: Star, variant: 'warning' },
  { pattern: /新增/, shape: 'Flower', icon: TrendCharts, variant: 'tertiary' },
  { pattern: /在场/, shape: 'Gem', icon: Location, variant: 'tonal' },
  { pattern: /团课/, shape: 'Cookie4Sided', icon: Calendar, variant: 'primary' },
  { pattern: /私教/, shape: 'Clover4Leaf', icon: Timer, variant: 'tertiary' },
] as const
const fallback = { shape: 'Cookie6Sided', icon: User, variant: 'primary' } as const
const cards = computed(() => props.items.map(item => ({
  ...item, badge: badges.find(badge => badge.pattern.test(item.label)) ?? fallback,
})))
</script>
<template>
  <div class="kpi-grid">
    <article v-for="item in cards" :key="item.label" class="kpi-card">
      <div class="split">
        <span>{{ item.label }}</span>
        <M3ShapeBadge :shape="item.badge.shape" :variant="item.badge.variant" :size="40" aria-hidden="true">
          <component :is="item.badge.icon" />
        </M3ShapeBadge>
      </div>
      <strong :class="{ compact: String(item.value).length > 7 }">{{ item.value }}</strong>
    </article>
  </div>
</template>
<style scoped>
.kpi-grid { display: flex; flex-wrap: wrap; gap: 14px; margin-bottom: 18px }
.kpi-card {
  container-type: inline-size;
  min-width: 0;
  flex: 1 1 146px;
  background: var(--md-sys-color-surface-container-low);
  padding: 16px clamp(12px, 1.4vw, 20px) 20px;
  border-radius: 28px;
  font: var(--md-sys-typescale-label-large-emphasized);
  transition: transform var(--spatial), background-color var(--effects);
}
.kpi-card:first-child { background: var(--md-sys-color-primary-container); color: var(--md-sys-color-on-primary-container) }
.kpi-card:nth-child(3) { background: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.kpi-card:only-child { max-width: 380px }
.kpi-card:hover { transform: translateY(-4px) }
.kpi-card .split { gap: 4px }
.kpi-card strong {
  display: block;
  font: var(--md-sys-typescale-display-small-emphasized);
  font-size: clamp(24px, 21cqi, 36px);
  font-variant-numeric: tabular-nums;
  letter-spacing: -.045em;
  margin-top: 8px;
  overflow-wrap: anywhere;
}
.kpi-card strong.compact { font-size: clamp(18px, 15cqi, 32px) }
@media (min-width: 501px) and (max-width: 1100px) {
  .kpi-grid:has(> :nth-child(5)) .kpi-card { flex-basis: 28% }
  .kpi-grid:not(:has(> :nth-child(5))) .kpi-card { flex-basis: 21%; padding-inline: 12px }
}
@media (min-width: 501px) and (max-width: 700px) {
  .kpi-grid:not(:has(> :nth-child(5))) .kpi-card { flex-basis: 42% }
}
@media (max-width: 500px) {
  .kpi-grid { display: grid; gap: 8px; grid-template-columns: repeat(2, minmax(0, 1fr)) }
  .kpi-card { padding: 12px }
  .kpi-card:last-child:nth-child(odd) { grid-column: 1 / -1 }
}
</style>
