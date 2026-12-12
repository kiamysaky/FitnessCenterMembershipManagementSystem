<script setup lang="ts">
import { computed, useId } from 'vue'

const props = withDefaults(defineProps<{ value: number; max?: number }>(), { max: 100 })
const id = useId()
const progress = computed(() => props.max > 0 ? Math.min(1, Math.max(0, props.value / props.max)) : 0)
const end = computed(() => 2 + progress.value * 296)
const wave = Array.from({ length: 333 }, (_, i) =>
  (i ? 'L' : 'M') + i + ' ' + (8 + Math.sin(i * Math.PI / 14) * 3).toFixed(2)).join('')
</script>
<template>
  <svg class="wavy" viewBox="0 0 300 16" preserveAspectRatio="none" role="progressbar"
    :aria-valuenow="Math.round(progress * 100)" fill="none" stroke-width="4" stroke-linecap="round">
    <defs>
      <linearGradient :id="id + '-color'">
        <stop stop-color="var(--md-sys-color-primary)" />
        <stop offset="1" stop-color="var(--md-sys-color-tertiary)" />
      </linearGradient>
      <clipPath :id="id"><rect :width="end + 2" height="16" rx="2" /></clipPath>
    </defs>
    <line v-if="progress < 1" :x1="progress ? Math.min(end + 8, 298) : 2" x2="298" y1="8" y2="8"
      stroke="var(--md-sys-color-surface-container-highest)" />
    <g v-if="progress" :clip-path="'url(#' + id + ')'">
      <path :d="wave" :stroke="'url(#' + id + '-color)'" />
    </g>
  </svg>
</template>
<style scoped>
.wavy { width: 100%; height: 16px; display: block }
path { animation: wave 1.6s linear infinite }
@keyframes wave { to { transform: translateX(-28px) } }
</style>
