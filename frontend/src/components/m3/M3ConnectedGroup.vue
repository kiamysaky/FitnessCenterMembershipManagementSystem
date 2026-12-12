<script setup lang="ts" generic="T extends string | boolean | number">
defineProps<{ options: readonly { value: T; label: string; disabled?: boolean }[] }>()
const model = defineModel<T>({ required: true })
</script>
<template>
  <div role="group" class="connected">
    <button v-for="item in options" :key="String(item.value)" type="button" :disabled="item.disabled"
      :aria-pressed="model === item.value" @click="model = item.value">{{ item.label }}</button>
  </div>
</template>
<style scoped>
.connected { display: inline-flex; gap: 2px }
button {
  cursor: pointer;
  padding: 8px 16px;
  min-height: var(--control-height);
  border: 0;
  border-radius: 8px;
  background: var(--md-sys-color-secondary-container);
  color: var(--md-sys-color-on-secondary-container);
  font: var(--md-sys-typescale-label-large-emphasized);
  transition: border-radius var(--spatial-fast), transform var(--spatial-fast), background-color var(--effects-fast), color var(--effects-fast);
}
button:first-child { border-start-start-radius: 999px; border-end-start-radius: 999px }
button:last-child { border-start-end-radius: 999px; border-end-end-radius: 999px }
button[aria-pressed="true"] { border-radius: 999px; background: var(--md-sys-color-primary); color: var(--md-sys-color-on-primary) }
button:disabled { cursor: default; opacity: .5 }
button:enabled:active { transform: scale(.96); border-radius: 12px }
</style>
