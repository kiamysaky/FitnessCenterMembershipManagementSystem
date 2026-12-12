<script setup lang="ts">
import { computed, ref } from 'vue'
import { dashboardApi } from '@/api/operations'
import { announcementsApi } from '@/api/community'
import { cardsApi } from '@/api/cards'
import { useQuery } from '@/utils/query'
import { money } from '@/utils/format'
import { cardTypes, type CardType } from '@/types/enums'
import { Bell, Refresh, Warning } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3LoadingIndicator from '@/components/m3/M3LoadingIndicator.vue'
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
  { label: '预警会员卡', value: alertsFailed.value ? '—' : alerts.value?.length ?? '—' },
])
const distribution = computed(() => data.value?.cardTypeDistribution.map(row => ({
  ...row, name: cardTypes[row.name as CardType] ?? row.name,
})) ?? [])
const auth = useAuthStore()
const date = new Intl.DateTimeFormat('zh-CN', { timeZone: 'Asia/Shanghai', month: 'long', day: 'numeric', weekday: 'long' })
const period = ref('monthly')
const periods = [{ value: 'monthly', label: '近 6 个月' }, { value: 'daily', label: '近 30 天' }]
const rank = ref('courses')
const rankings = [{ value: 'courses', label: '热门团课' }, { value: 'coaches', label: '教练课时' }]
const busy = computed(() => loading.value || noticesLoading.value || alertsLoading.value)
function refresh() { void Promise.all([reload(), reloadNotices(), reloadAlerts()]) }
</script>

<template>
  <header class="office-hero welcome">
    <div>
      <span class="eyebrow">经营看板 · {{ date.format(new Date()) }}</span>
      <h1>欢迎回来，{{ auth.user?.realName }}</h1>
      <p v-if="data && !failed">目前有 {{ data.kpi.activeInGymCount }} 人在场，未来 7 天内有 {{ data.kpi.expiringCards }} 张会员卡到期。</p>
    </div>
    <el-button type="primary" :icon="Refresh" :loading="busy" @click="refresh">刷新数据</el-button>
    <svg class="track" viewBox="0 0 300 180" aria-hidden="true" fill="none">
      <g transform="rotate(-32 150 90)" stroke="currentColor" stroke-width="8">
        <rect v-for="n in 5" :key="n" :x="n * 15 - 15" :y="n * 15 - 15" :width="330 - n * 30"
          :height="210 - n * 30" :rx="105 - n * 15" />
      </g>
    </svg>
  </header>
  <el-alert v-if="failed" type="error" title="经营数据加载失败" show-icon :closable="false" />
  <M3LoadingIndicator v-else-if="loading && !data" class="load-center" contained />
  <div v-else :aria-busy="busy">
    <KpiGrid :items="kpi" />
    <div v-if="data" class="office-panel">
      <div class="split analysis">
        <h2>营收与会员增长</h2>
        <M3ConnectedGroup v-model="period" aria-label="趋势周期" :options="periods" />
      </div>
      <div class="chart-grid">
        <section class="section-card">
          <span class="eyebrow">Revenue</span><h3>营收趋势 <small>元</small></h3>
          <LineTrendChart label="营收" :trend="period === 'daily' ? data.dailyRevenueTrend : data.revenueTrend" unit=" 元" />
        </section>
        <section class="section-card">
          <span class="eyebrow">Membership</span><h3>新增会员 <small>人</small></h3>
          <LineTrendChart label="新增会员" :trend="period === 'daily' ? data.dailyNewMemberTrend : data.newMemberTrend" unit=" 人" color="tertiary" />
        </section>
        <section class="section-card">
          <span class="eyebrow">Distribution</span><h3>会员卡种占比</h3>
          <DonutShareChart :data="distribution" />
        </section>
        <section class="section-card">
          <div class="split ranking">
            <div><span class="eyebrow">Ranking</span><h3>运营排行</h3></div>
            <M3ConnectedGroup v-model="rank" aria-label="运营排行" :options="rankings" />
          </div>
          <BarRankChart v-if="rank === 'courses'" label="热门团课" :data="data.popularCourses" unit=" 人次" />
          <BarRankChart v-else label="教练课时排行" :data="data.coachRanking" unit=" 课时" />
        </section>
      </div>
    </div>
  </div>
  <div class="two-columns stack-gap">
    <section class="section-card">
      <div class="split toolbar">
        <h2 class="office-label"><M3ShapeBadge shape="SoftBurst" variant="tertiary" aria-hidden="true"><Bell /></M3ShapeBadge>场馆公告</h2>
        <RouterLink to="/notices">全部公告</RouterLink>
      </div>
      <AnnouncementList :rows="notices?.records ?? []" :loading="noticesLoading" :failed="noticesFailed" expressive />
    </section>
    <section class="section-card">
      <div class="split toolbar">
        <h2 class="office-label"><M3ShapeBadge shape="Slanted" variant="warning" aria-hidden="true"><Warning /></M3ShapeBadge>卡务预警</h2>
        <RouterLink :to="{ name: 'member-cards', query: { tab: 'alerts' } }">全部预警</RouterLink>
      </div>
      <CardAlertTable :rows="(alerts ?? []).slice(0, 5)" :loading="alertsLoading" :failed="alertsFailed" compact />
    </section>
  </div>
</template>

<style scoped>
.welcome { position: relative; isolation: isolate; overflow: hidden }
.track { position: absolute; height: 140%; right: 3%; z-index: -1; color: var(--md-sys-color-primary); opacity: .13; pointer-events: none }
.analysis { margin-block: 24px 14px }
h2 { font: var(--md-sys-typescale-title-large-emphasized) }
h3 { font: var(--md-sys-typescale-title-medium-emphasized); margin: 2px 0 14px }
h3 small { margin-left: 4px; color: var(--muted); font: var(--md-sys-typescale-label-medium) }
.ranking { margin-bottom: 14px }
.ranking h3 { margin-bottom: 0 }
.two-columns { grid-template-columns: repeat(auto-fit, minmax(min(380px, 100%), 1fr)) }
.chart-grid { grid-template-columns: repeat(2, minmax(0, 1fr)) }
@container (width < 750px) {
  .chart-grid { grid-template-columns: minmax(0, 1fr) }
}
</style>
