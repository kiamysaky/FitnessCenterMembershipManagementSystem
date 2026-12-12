<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { reducedMotion } from '@/utils/m3Spring'
import { useShape } from './useShape'

withDefaults(defineProps<{ contained?: boolean; size?: number }>(), { size: 48 })
const sequence = ['SoftBurst', 'Cookie9Sided', 'Pentagon', 'Pill', 'Sunny', 'Cookie4Sided', 'Oval'] as const
const index = ref(0)
const path = useShape(() => sequence[index.value], 'defaultSpatial')
const motion = reducedMotion()
let timer: number | undefined
function sync() {
  window.clearInterval(timer)
  if (!motion.matches) timer = window.setInterval(() => {
    index.value = (index.value + 1) % sequence.length
  }, 650)
}
onMounted(() => {
  sync()
  motion.addEventListener('change', sync)
})
onBeforeUnmount(() => {
  window.clearInterval(timer)
  motion.removeEventListener('change', sync)
})
</script>
<template>
  <span class="indicator" role="status" aria-label="正在加载" :class="{ contained }"
    :style="{ width: size + 'px', height: size + 'px' }">
    <svg viewBox="0 0 100 100" aria-hidden="true"><path :d="path" /></svg>
  </span>
</template>
<style scoped>
.indicator { display: inline-grid; place-items: center; color: var(--md-sys-color-primary) }
.contained { border-radius: 50%; background: var(--md-sys-color-primary-container); color: var(--md-sys-color-on-primary-container) }
svg { width: 100%; fill: currentColor; animation: rotate-shape 4.5s linear infinite }
.contained svg { width: 68% }
@keyframes rotate-shape { to { transform: rotate(1turn) } }
</style>
