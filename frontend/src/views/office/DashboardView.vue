<script setup lang="ts">
import { computed, ref } from 'vue'
import { dashboardApi } from '@/api/operations'
import { announcementsApi } from '@/api/community'
import { cardsApi } from '@/api/cards'
import { useQuery } from '@/utils/query'
import { money } from '@/utils/format'
import { cardTypes, type CardType } from '@/types/enums'
import PageHeading from '@/components/PageHeading.vue'
import KpiGrid from '@/components/KpiGrid.vue'
import AnnouncementList from '@/components/AnnouncementList.vue'
import CardAlertTable from '@/components/CardAlertTable.vue'
import LineTrendChart from '@/components/charts/LineTrendChart.vue'
import DonutShareChart from '@/components/charts/DonutShareChart.vue'
import BarRankChart from '@/components/charts/BarRankChart.vue'

const { data, loading, failed, reload } = useQuery(dashboardApi.overview)
const { data: notices, loading: noticesLoading, failed: noticesFailed, reload: reloadNotices } = useQuery(() => announcementsApi.list({ status: 'PUBLISHED', pageSize: 4 }))
const { data: alerts, loading: alertsLoading, failed: alertsFailed, reload: reloadAlerts } = useQuery(() => cardsApi.alerts())
const kpi = computed(() => [
  { label: '总会员', value: data.value?.kpi.totalMembers ?? '—' },
  { label: '本月新增', value: data.value?.kpi.newMembersThisMonth ?? '—' },
  { label: '本月营收', value: money(data.value?.kpi.revenueThisMonth) },
  { label: '实时在场', value: data.value?.kpi.activeInGymCount ?? '—' },
  { label: '预警会员卡', value: alerts.value?.length ?? '—' },
])
const distribution = computed(() => data.value?.cardTypeDistribution.map(row => ({
  ...row, name: cardTypes[row.name as CardType] ?? row.name,
})) ?? [])
const rank = ref('courses')
function refresh() { void Promise.all([reload(), reloadNotices(), reloadAlerts()]) }
</script>

<template>
  <PageHeading title="经营看板" description="查看营收、会员增长和场馆运营情况。">
    <template #actions><el-button :loading="loading" @click="refresh">刷新数据</el-button></template>
  </PageHeading>
  <el-alert v-if="failed" type="error" title="经营数据加载失败" show-icon :closable="false" />
  <div v-loading="loading">
    <KpiGrid :items="kpi" />
    <div v-if="data" class="chart-grid">
      <section class="section-card"><h2 class="section-title">近 6 月营收</h2><LineTrendChart label="营收" :trend="data.revenueTrend" unit=" 元" /></section>
      <section class="section-card"><h2 class="section-title">近 6 月新增会员</h2><LineTrendChart label="新增会员" :trend="data.newMemberTrend" unit=" 人" color="#159986" /></section>
      <section class="section-card"><h2 class="section-title">会员卡种占比</h2><DonutShareChart :data="distribution" /></section>
      <section class="section-card">
        <el-tabs v-model="rank" aria-label="运营排行">
          <el-tab-pane label="热门团课" name="courses" lazy><BarRankChart label="热门团课" :data="data.popularCourses" unit=" 人次" /></el-tab-pane>
          <el-tab-pane label="教练课时" name="coaches" lazy><BarRankChart label="教练课时排行" :data="data.coachRanking" unit=" 课时" /></el-tab-pane>
        </el-tabs>
      </section>
    </div>
  </div>
  <div class="two-columns stack-gap">
    <section class="section-card">
      <div class="split"><h2 class="section-title">场馆公告</h2><RouterLink to="/notices">全部公告</RouterLink></div>
      <AnnouncementList :rows="notices?.records ?? []" :loading="noticesLoading" :failed="noticesFailed" />
    </section>
    <section class="section-card">
      <div class="split"><h2 class="section-title">卡务预警速览</h2><RouterLink :to="{ name: 'member-cards', query: { tab: 'alerts' } }">全部预警</RouterLink></div>
      <CardAlertTable :rows="(alerts ?? []).slice(0, 5)" :loading="alertsLoading" :failed="alertsFailed" compact />
    </section>
  </div>
</template>
