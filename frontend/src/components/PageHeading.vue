<script setup lang="ts">
import { useRoute } from 'vue-router'

defineProps<{ title: string; description?: string; eyebrow?: string }>()
const route = useRoute()
</script>
<template>
  <header class="page-heading">
    <div>
      <span class="eyebrow">{{ eyebrow || String(route.name ?? 'Fitness Center').replaceAll('-', ' ') }}</span>
      <h1>{{ title }}</h1>
      <p v-if="description">{{ description }}</p>
    </div>
    <div v-if="$slots.actions" class="page-actions"><slot name="actions" /></div>
  </header>
</template>
