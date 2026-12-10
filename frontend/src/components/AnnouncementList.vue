<script setup lang="ts">
import type { AnnouncementVO } from '@/types/responses'
import { timestamp } from '@/utils/format'
defineProps<{ rows: readonly AnnouncementVO[]; loading?: boolean; failed?: boolean }>()
</script>
<template>
  <div v-loading="loading">
    <el-alert v-if="failed" type="error" title="公告加载失败" show-icon :closable="false" />
    <el-empty v-else-if="!rows.length" :image-size="60" description="暂无公告" />
    <article v-for="row in rows" :key="row.id" class="record-item">
      <div class="split"><strong>{{ row.title }}</strong><el-tag v-if="row.pinned" size="small">置顶</el-tag></div>
      <p>{{ row.content }}</p><time>{{ timestamp(row.publishedAt) }}</time>
      <div v-if="$slots.actions" class="stack-gap"><slot name="actions" :row="row" /></div>
    </article>
  </div>
</template>
