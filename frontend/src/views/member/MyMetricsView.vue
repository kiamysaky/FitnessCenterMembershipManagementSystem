<script setup lang="ts">
import MetricSummary from '@/views/shared/MetricSummary.vue'
import BodyMetricsPanel from '@/components/BodyMetricsPanel.vue'
import PageHeading from '@/components/PageHeading.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
</script>
<template>
  <PageHeading title="我的体测" eyebrow="Body metrics" description="查看最近一次体测结果，点击图例可显示或隐藏对应曲线。" />
  <div v-if="auth.user?.memberId != null" class="office-panel">
    <BodyMetricsPanel :member-id="auth.user.memberId">
      <template #summary="{ latest }"><MetricSummary :latest="latest" /></template>
    </BodyMetricsPanel>
  </div>
  <el-empty v-else description="当前账号未绑定会员档案" />
</template>

<style scoped>
.office-panel :deep(.chart) { height: clamp(260px, 32vh, 400px) }
</style>
