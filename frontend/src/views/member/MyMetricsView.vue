<script setup lang="ts">
import BodyMetricsPanel from '@/components/BodyMetricsPanel.vue'
import PageHeading from '@/components/PageHeading.vue'
import { useAuthStore } from '@/stores/auth'
const auth = useAuthStore()
</script>
<template>
  <PageHeading title="我的体测" description="查看体重、BMI、体脂率趋势与历史体测明细。" />
  <BodyMetricsPanel v-if="auth.user?.memberId != null" :member-id="auth.user.memberId" />
  <el-empty v-else description="当前账号未绑定会员档案" />
</template>
