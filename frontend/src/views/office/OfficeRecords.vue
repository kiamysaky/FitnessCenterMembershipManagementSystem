<script setup lang="ts">
import M3LoadingIndicator from '@/components/m3/M3LoadingIndicator.vue'

defineProps<{ loading: boolean; failed: boolean; empty: boolean; emptyText: string }>()
defineEmits<{ retry: [] }>()
</script>

<template>
  <div :aria-busy="loading">
    <M3LoadingIndicator v-if="loading" class="load-center" contained />
    <div v-else-if="failed" class="page-actions" role="alert">
      加载失败，请重试
      <el-button @click="$emit('retry')">重新加载</el-button>
    </div>
    <el-empty v-else-if="empty" :image-size="72" :description="emptyText" />
    <slot v-else />
  </div>
</template>
