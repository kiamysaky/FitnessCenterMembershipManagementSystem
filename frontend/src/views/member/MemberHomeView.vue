<script setup lang="ts">
import { computed } from 'vue'
import { Calendar, CreditCard, Refresh, Ticket, User, Wallet, Warning } from '@element-plus/icons-vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3WavyProgress from '@/components/m3/M3WavyProgress.vue'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
import { useAuthStore } from '@/stores/auth'
import { M3Shapes } from '@/utils/m3Shapes'
import { cardsApi, plansApi } from '@/api/cards'
import { announcementsApi } from '@/api/community'
import AnnouncementList from '@/components/AnnouncementList.vue'
import PagePager from '@/components/PagePager.vue'
import { cardAlertTypes, cardStatuses, cardTypes } from '@/types/enums'
import { money } from '@/utils/format'
import { useLocalPage, useQuery } from '@/utils/query'

const { data, failed, loading, reload } = useQuery(() => cardsApi.list())
const { data: alerts, failed: alertsFailed, loading: alertsLoading, reload: reloadAlerts } = useQuery(() => cardsApi.alerts())
const { data: news, failed: newsFailed, loading: newsLoading, reload: reloadNews } = useQuery(() => announcementsApi.list({ status: 'PUBLISHED', pageSize: 4 }))
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows, 6)
const auth = useAuthStore()
const { data: plans, reload: reloadPlans } = useQuery(() => plansApi.list({ cardType: 'STORED_VALUE' }))
const initial = computed(() => new Map(plans.value?.map(plan => [plan.id, plan.initialBalance])))
const busy = computed(() => loading.value || newsLoading.value || alertsLoading.value)
const alertRows = computed(() => alerts.value ?? [])
const { page: alertPage, pageSize: alertSize, visible: warnings } = useLocalPage(alertRows, 4)
const badges = {
  MONTHLY: { shape: 'Arch', icon: Calendar }, QUARTERLY: { shape: 'Gem', icon: Calendar },
  YEARLY: { shape: 'Sunny', icon: CreditCard }, TIMES: { shape: 'Cookie6Sided', icon: Ticket },
  STORED_VALUE: { shape: 'Squircle', icon: Wallet }, PRIVATE_PACKAGE: { shape: 'Clover4Leaf', icon: User },
} as const
function refresh() { void Promise.all([reload(), reloadAlerts(), reloadNews(), reloadPlans()]) }
</script>

<template>
  <header class="office-hero welcome">
    <div>
      <span class="eyebrow">会员中心 · {{ auth.user?.memberNo || auth.user?.username }}</span>
      <h1>欢迎回来，{{ auth.user?.realName }}</h1>
      <p v-if="alerts && !alertsFailed && alerts.length">有 {{ alerts.length }} 张卡需要留意有效期或剩余额度。</p>
      <p v-else>今天想练什么？<RouterLink to="/member/courses">去选团课</RouterLink></p>
    </div>
    <el-button :icon="Refresh" :loading="busy" type="primary" @click="refresh">刷新数据</el-button>
    <svg viewBox="0 0 280 180" aria-hidden="true">
      <path :d="M3Shapes.getPath('Cookie9Sided')" transform="translate(36 -22) scale(2.2)" />
      <path :d="M3Shapes.getPath('Sunny')" transform="translate(210 68) scale(.85)" />
    </svg>
  </header>
  <section class="section-card office-panel">
    <div class="split"><h2 class="section-title">我的会员卡</h2><RouterLink to="/member/bills">消费账单</RouterLink></div>
    <OfficeRecords :loading="loading" :failed="failed" :empty="!rows.length" empty-text="暂无会员卡，可联系前台办理" @retry="refresh">
      <div class="office-grid">
        <article v-for="row in visible" :key="row.id" class="office-tile pass" :class="row.cardType">
          <header class="split">
            <div class="office-label">
              <M3ShapeBadge :shape="badges[row.cardType].shape" :size="54" variant="primary" aria-hidden="true">
                <component :is="badges[row.cardType].icon" />
              </M3ShapeBadge>
              <h2>{{ cardTypes[row.cardType] }}</h2>
            </div>
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'warning'">{{ cardStatuses[row.status] }}</el-tag>
          </header>
          <span class="serial">{{ row.cardNo }}</span>
          <div v-if="row.cardType === 'TIMES' || row.cardType === 'PRIVATE_PACKAGE'">
            <div class="split"><span>剩余次数</span><span><strong>{{ row.remainingTimes }}</strong> / {{ row.totalTimes }} 次</span></div>
            <M3WavyProgress :value="row.remainingTimes" :max="row.totalTimes" :aria-label="row.cardNo + ' 剩余次数占比'" />
          </div>
          <div v-else-if="row.cardType === 'STORED_VALUE'">
            <div class="split"><span>储值余额</span><strong>{{ money(row.balance) }}</strong></div>
            <template v-if="initial.get(row.planId)">
              <M3WavyProgress :value="row.balance" :max="initial.get(row.planId)" :aria-label="row.cardNo + ' 相对套餐初始金额的余额'" />
              <small>满格参考 · 套餐初始金额 {{ money(initial.get(row.planId)) }}</small>
            </template>
          </div>
          <footer class="split">
            <div><small>开卡日期</small>{{ row.startDate }}</div>
            <div><small>到期日期</small>{{ row.endDate ?? '长期有效' }}</div>
          </footer>
        </article>
      </div>
    </OfficeRecords>
    <PagePager v-model="page" :page-size="pageSize" :total="rows.length" />
  </section>
  <div class="two-columns stack-gap">
    <section class="section-card">
      <div class="split"><h2 class="section-title">到期与余额提醒</h2><el-tag v-if="alerts && !alertsFailed" type="warning">{{ alerts.length }} 张</el-tag></div>
      <OfficeRecords :loading="alertsLoading" :failed="alertsFailed" :empty="!alertRows.length" empty-text="暂无会员卡预警" @retry="reloadAlerts">
        <article v-for="row in warnings" :key="row.cardId" class="record-item">
          <header class="office-label">
            <M3ShapeBadge shape="Slanted" variant="warning" aria-hidden="true"><Warning /></M3ShapeBadge>
            <div><strong>{{ cardTypes[row.cardType] }}</strong><small class="office-meta">{{ row.cardNo }}</small></div>
          </header>
          <p v-if="row.endDate">{{ row.endDate }} 到期 · 剩余 {{ row.remainingDays }} 天</p>
          <p v-if="row.cardType === 'STORED_VALUE'">余额 {{ money(row.balance) }}</p>
          <p v-if="row.cardType === 'PRIVATE_PACKAGE' || row.cardType === 'TIMES'">剩余 {{ row.remainingTimes }} 次</p>
          <div class="page-actions"><el-tag v-for="type in row.alertTypes" :key="type" type="warning">{{ cardAlertTypes[type] }}</el-tag></div>
        </article>
      </OfficeRecords>
      <PagePager v-model="alertPage" :total="alertRows.length" :page-size="alertSize" />
    </section>
    <section class="section-card portal-news">
      <div class="split"><h2 class="section-title">场馆公告</h2><RouterLink to="/member/notices">全部公告</RouterLink></div>
      <AnnouncementList expressive :rows="news?.records ?? []" :failed="newsFailed" :loading="newsLoading" />
    </section>
  </div>
</template>

<style scoped>
.welcome { position: relative; overflow: hidden; isolation: isolate }
.welcome svg { position: absolute; height: 135%; right: 7%; z-index: -1; fill: var(--md-sys-color-primary); opacity: .12 }
.welcome a { color: inherit; text-decoration: underline; text-underline-offset: 4px }
.two-columns { grid-template-columns: repeat(auto-fit, minmax(min(365px, 100%), 1fr)) }
.pass {
  --tint: var(--md-sys-color-secondary-container);
  position: relative;
  isolation: isolate;
  overflow: hidden;
  min-height: 214px;
  background: linear-gradient(118deg, var(--tint), color-mix(in srgb, var(--tint) 55%, var(--panel)));
  font-variant-numeric: tabular-nums;
}
.pass::before {
  content: '';
  position: absolute;
  inset: 0;
  background: repeating-radial-gradient(ellipse 23% 35% at 92% 4%, transparent 0 9px, currentColor 10px 11px);
  mask-image: radial-gradient(ellipse 60% 90% at top right, currentColor, transparent);
  opacity: .06;
  z-index: -1;
}
.STORED_VALUE, .QUARTERLY { --tint: var(--md-sys-color-tertiary-container) }
.PRIVATE_PACKAGE, .YEARLY { --tint: var(--md-sys-color-primary-container) }
.serial { letter-spacing: .12em; font: var(--md-sys-typescale-title-medium-emphasized) }
.pass strong { font: var(--md-sys-typescale-headline-small-emphasized) }
.pass .wavy { margin: 5px 0; --md-sys-color-surface-container-highest: color-mix(in srgb, var(--muted) 26%, transparent) }
.pass footer { border-color: color-mix(in srgb, currentColor 14%, transparent); font-weight: 600 }
</style>
