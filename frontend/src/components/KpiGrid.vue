<script setup lang="ts">
defineProps<{ items: { label: string; value: string | number }[] }>()
</script>
<template>
  <div class="kpi-grid">
    <article v-for="item in items" :key="item.label" class="kpi-card">
      <span>{{ item.label }}</span><strong>{{ item.value }}</strong>
    </article>
  </div>
</template>
