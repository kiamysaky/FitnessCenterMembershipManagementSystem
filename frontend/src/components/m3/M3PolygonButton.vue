<script setup lang="ts">
import { computed, ref } from 'vue'
import type { ShapeName } from '@/utils/m3Shapes'
import { useShape } from './useShape'

const props = withDefaults(defineProps<{
  idleShape?: ShapeName
  hoverShape?: ShapeName
  activeShape?: ShapeName
  pressed?: boolean
  active?: boolean
  disabled?: boolean
  variant?: 'primary' | 'tonal' | 'tertiary' | 'surface'
  size?: 'sm' | 'md' | 'lg'
}>(), { idleShape: 'Squircle', hoverShape: 'SoftBurst', activeShape: 'Cookie6Sided', variant: 'tonal', size: 'md' })

const hover = ref(false)
const down = ref(false)
const pressing = computed(() => !props.disabled && (props.pressed || down.value))
const path = useShape(() => pressing.value ? 'Square' : props.active ? props.activeShape
  : hover.value && !props.disabled ? props.hoverShape : props.idleShape)

function leave() {
  down.value = false
  hover.value = false
}
</script>
<template>
  <button type="button" class="poly-button" :class="[size, variant, { pressing, active }]"
    :aria-pressed="active || pressed" :disabled="disabled"
    @pointerenter="hover = $event.pointerType !== 'touch'" @pointerleave="leave" @pointercancel="leave"
    @pointerdown="down = $event.button === 0" @pointerup="down = false" @blur="leave"
    @keydown.space="down = true" @keydown.enter="down = true" @keyup="down = false">
    <svg class="shape-bg" viewBox="0 0 100 100" aria-hidden="true"><path :d="path" /></svg>
    <span class="shape-content"><slot /></span>
  </button>
</template>
<style scoped>
.poly-button {
  --size: 48px;
  --paint: var(--md-sys-color-secondary-container);
  color: var(--md-sys-color-on-secondary-container);
  position: relative;
  display: inline-grid;
  place-items: center;
  flex: none;
  width: var(--size);
  height: var(--size);
  padding: 0;
  background: transparent;
  border: 0;
  border-radius: 50%;
  cursor: pointer;
  transition: transform var(--spatial-fast), color var(--effects-fast), filter var(--effects-fast);
}
.sm { --size: 40px }
.lg { --size: 64px }
.surface { --paint: var(--md-sys-color-surface-container); color: var(--ink) }
.tertiary { --paint: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.primary, .active { --paint: var(--md-sys-color-primary); color: var(--md-sys-color-on-primary) }
.poly-button:disabled { cursor: default; opacity: .45 }
.poly-button:enabled:hover { transform: scale(1.06); filter: drop-shadow(0 4px 6px var(--soft-shadow)) }
.poly-button.pressing:enabled { transform: scale(.92) }
.shape-bg { fill: var(--paint); stroke: color-mix(in srgb, currentColor 10%, transparent); stroke-width: 1.5 }
</style>
