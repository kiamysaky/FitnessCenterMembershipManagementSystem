<script setup lang="ts">
import { Promotion } from '@element-plus/icons-vue'
import type { AnnouncementVO } from '@/types/responses'
import { timestamp } from '@/utils/format'
import M3LoadingIndicator from './m3/M3LoadingIndicator.vue'
import M3ShapeBadge from './m3/M3ShapeBadge.vue'

defineProps<{ rows: readonly AnnouncementVO[]; loading?: boolean; failed?: boolean; expressive?: boolean }>()
</script>
<template>
  <div :aria-busy="loading">
    <M3LoadingIndicator v-if="loading" contained class="load-center" />
    <el-alert v-else-if="failed" type="error" title="公告加载失败" show-icon :closable="false" />
    <el-empty v-else-if="!rows.length" :image-size="60" description="暂无公告" />
    <template v-else>
      <article v-for="row in rows" :key="row.id" class="record-item">
        <header>
          <M3ShapeBadge :shape="row.pinned ? (expressive ? 'SoftBurst' : 'Sunny') : 'Squircle'" :variant="row.pinned ? 'tertiary' : 'tonal'"
            :size="36" aria-hidden="true"><Promotion /></M3ShapeBadge>
          <strong>{{ row.title }}</strong>
          <el-tag v-if="row.pinned" size="small">置顶</el-tag>
        </header>
        <p>{{ row.content }}</p>
        <time :datetime="row.publishedAt ?? undefined">{{ timestamp(row.publishedAt) }}</time>
        <div v-if="$slots.actions" class="page-actions stack-gap"><slot name="actions" :row="row" /></div>
      </article>
    </template>
  </div>
</template>
<style scoped>
header { display: flex; align-items: center; gap: 10px }
header strong { margin-right: auto }
</style>
