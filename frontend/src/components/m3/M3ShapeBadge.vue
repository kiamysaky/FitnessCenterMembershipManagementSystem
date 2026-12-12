<script setup lang="ts">
import type { ShapeName } from '@/utils/m3Shapes'
import { useShape } from './useShape'

const props = withDefaults(defineProps<{
  shape?: ShapeName
  size?: number
  variant?: 'primary' | 'tonal' | 'tertiary' | 'surface' | 'warning'
}>(), { shape: 'Cookie6Sided', size: 44, variant: 'tonal' })
const path = useShape(() => props.shape)
</script>
<template>
  <span class="shape-badge" :class="variant" :style="{ width: size + 'px', height: size + 'px' }">
    <svg class="shape-bg" viewBox="0 0 100 100" aria-hidden="true"><path :d="path" /></svg>
    <span class="shape-content"><slot /></span>
  </span>
</template>
<style scoped>
.shape-badge { position: relative; display: inline-grid; place-items: center; flex: none; font: var(--md-sys-typescale-label-large-emphasized) }
.tonal { fill: var(--md-sys-color-primary-container); color: var(--md-sys-color-on-primary-container) }
.primary { fill: var(--md-sys-color-primary); color: var(--md-sys-color-on-primary) }
.tertiary { fill: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.surface { fill: var(--md-sys-color-surface-container-high); color: var(--ink) }
.warning { fill: var(--md-sys-color-warning-container); color: var(--md-sys-color-on-warning-container) }
</style>
