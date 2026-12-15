<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { cardsApi, plansApi } from '@/api/cards'
import CardAlertTable from '@/components/CardAlertTable.vue'
import { CreditCard, Plus, Refresh, Wallet } from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3WavyProgress from '@/components/m3/M3WavyProgress.vue'
import OfficeRecords from './OfficeRecords.vue'
import { statusOptions } from './filters'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { cardStatuses, cardTypes, externalPayments, type CardStatus } from '@/types/enums'
import type { OpenCardRequest, ReasonRequest, RenewCardRequest } from '@/types/requests'
import type { CardPlanVO, MemberCardVO } from '@/types/responses'
import { money } from '@/utils/format'
import { amountRule, choices, openForm, runAction } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

const route = useRoute()
const tab = ref(route.query.tab === 'alerts' ? 'alerts' : 'cards')
watch(() => route.query.tab, value => { tab.value = value === 'alerts' ? 'alerts' : 'cards' })
const memberId = ref<number>()
const { data, loading, failed, reload } = useQuery(() => cardsApi.list(memberId.value))
const { data: alerts, loading: alertsLoading, failed: alertsFailed, reload: reloadAlerts } = useQuery(() => cardsApi.alerts(memberId.value))
const tabs = computed(() => [
  { value: 'cards', label: '全部持卡' },
  { value: 'alerts', label: '到期与低余额预警' + (alerts.value && !alertsFailed.value ? '（' + alerts.value.length + '）' : '') },
])
const status = ref<CardStatus | ''>('')
const statuses = statusOptions(cardStatuses, '全部状态')
const rows = computed(() => (data.value ?? []).filter(row => !status.value || row.status === status.value))
const { page, pageSize, visible } = useLocalPage(rows)
watch([memberId, status], () => { page.value = 1 })
function refresh() { return Promise.all([reload(), reloadAlerts()]) }
watch(memberId, refresh)
const planOption = (row: CardPlanVO) => ({ value: row.id, label: row.planName + ' · ' + money(row.price) })
function openCard() {
  void runAction(async () => {
    const plans = await plansApi.list({ status: 'ON_SALE' })
    openForm<OpenCardRequest>({
      title: '办理开卡', initial: { memberId: memberId.value, paymentMethod: 'WECHAT' },
      fields: [
        { name: 'memberId', label: '会员', type: 'member', activeOnly: true, required: true, span: true },
        { name: 'planId', label: '在售套餐', type: 'select', options: plans.map(planOption), required: true, span: true },
        { name: 'paymentMethod', label: '支付方式', type: 'select', options: choices(externalPayments), required: true },
      ],
      confirm: ({ planId }) => '确认开卡并登记收款 ' + money(plans.find(plan => plan.id === planId)?.price) + '？',
      async submit(body) { await cardsApi.open(body); await refresh() },
    })
  })
}
function renew(row: MemberCardVO) {
  void runAction(async () => {
    const plans = await plansApi.list({ status: 'ON_SALE', cardType: row.cardType })
    const stored = row.cardType === 'STORED_VALUE'
    openForm<RenewCardRequest>({
      title: stored ? '储值充值' : '续费 / 加次', initial: { planId: plans.find(plan => plan.id === row.planId)?.id, paymentMethod: 'WECHAT' },
      fields: [
        { name: 'planId', label: '同卡型在售套餐', type: 'select', options: plans.map(planOption), required: true, span: true },
        ...(stored ? [{ name: 'amount', label: '充值金额（元）', type: 'number', required: true, ...amountRule } as const] : []),
        { name: 'paymentMethod', label: '支付方式', type: 'select', options: choices(externalPayments), required: true },
      ],
      confirm: body => '确认对会员卡 ' + row.cardNo + ' 登记收款 ' + money(stored ? body.amount : plans.find(plan => plan.id === body.planId)?.price) + '？',
      async submit(body) { await cardsApi.renew(row.id, body); await refresh() },
    })
  })
}
function restrict(row: MemberCardVO, loss: boolean) {
  openForm<ReasonRequest>({
    title: loss ? '挂失补卡' : '冻结会员卡', initial: {},
    fields: [{ name: 'reason', label: '原因', type: 'textarea', maxLength: 500 }],
    confirm: '确认' + (loss ? '挂失并补发会员卡 ' : '冻结会员卡 ') + row.cardNo + '？' + (loss ? '原卡将失效，余额与余次转入新卡。' : ''),
    async submit(body) { await (loss ? cardsApi.reportLoss(row.id, body) : cardsApi.freeze(row.id, body)); await refresh() },
  })
}
function unfreeze(row: MemberCardVO) {
  void runAction(async () => { await cardsApi.unfreeze(row.id); await refresh() }, {
    confirm: '确认解冻会员卡 ' + row.cardNo + '？', success: '会员卡已解冻',
  })
}
</script>
<template>
  <PageHeading title="会员卡务" eyebrow="Member cards" description="办理开卡与续费，跟进到期、余次和余额预警。">
    <template #actions><el-button type="primary" :icon="Plus" @click="openCard">办理开卡</el-button></template>
  </PageHeading>
  <section class="section-card office-panel">
    <div class="toolbar split">
      <M3ConnectedGroup v-model="tab" :options="tabs" aria-label="卡务视图" />
      <div class="toolbar office-search">
        <MemberPicker v-model="memberId" />
        <el-button :icon="Refresh" :loading="loading || alertsLoading" @click="refresh">刷新</el-button>
      </div>
    </div>
    <template v-if="tab === 'cards'">
      <M3ConnectedGroup v-model="status" class="statuses" :options="statuses" aria-label="会员卡状态" />
      <OfficeRecords :loading="loading" :failed="failed" :empty="!rows.length" empty-text="暂无匹配会员卡" @retry="reload">
        <article v-for="row in visible" :key="row.id" class="card-row">
          <header class="office-label">
            <M3ShapeBadge :shape="row.cardType === 'STORED_VALUE' ? 'Squircle' : 'Cookie6Sided'"
              :variant="row.status === 'ACTIVE' ? 'tonal' : 'surface'" aria-hidden="true">
              <Wallet v-if="row.cardType === 'STORED_VALUE'" /><CreditCard v-else />
            </M3ShapeBadge>
            <div>
              <strong>{{ row.planName?.trim() || row.cardNo }}</strong>
              <small v-if="row.planName?.trim()" class="office-meta">{{ row.cardNo }}</small>
              <small class="office-meta">{{ cardTypes[row.cardType] }} · 会员 ID {{ row.memberId }}</small>
            </div>
          </header>
          <div>
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : row.status === 'LOST' ? 'danger' : 'warning'">
              {{ cardStatuses[row.status] }}
            </el-tag>
            <small class="office-meta">{{ row.endDate ? row.endDate + ' 到期' : '长期有效' }}</small>
          </div>
          <div v-if="row.cardType === 'TIMES' || row.cardType === 'PRIVATE_PACKAGE'">
            剩余 <strong>{{ row.remainingTimes }}</strong> / {{ row.totalTimes }} 次
            <M3WavyProgress v-if="row.totalTimes > 0" :value="row.remainingTimes" :max="row.totalTimes" :aria-label="row.cardNo + ' 余次占比'" />
          </div>
          <div v-else-if="row.cardType === 'STORED_VALUE'">
            <span class="office-meta">储值余额</span><strong class="balance">{{ money(row.balance) }}</strong>
          </div>
          <div v-else><span class="office-meta">生效日期</span>{{ row.startDate }}</div>
          <div class="page-actions">
            <el-button v-if="!['FROZEN', 'LOST'].includes(row.status)" @click="renew(row)">{{ row.cardType === 'STORED_VALUE' ? '充值' : '续费 / 加次' }}</el-button>
            <el-button v-if="row.status === 'ACTIVE'" text type="warning" @click="restrict(row, false)">冻结</el-button>
            <el-button v-if="row.status === 'FROZEN'" text type="primary" @click="unfreeze(row)">解冻</el-button>
            <el-button v-if="['ACTIVE', 'FROZEN'].includes(row.status)" text type="danger" @click="restrict(row, true)">挂失补卡</el-button>
          </div>
        </article>
      </OfficeRecords>
      <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
    </template>
    <CardAlertTable v-else :key="memberId" :rows="alerts ?? []" :loading="alertsLoading" :failed="alertsFailed" show-member />
  </section>
</template>

<style scoped>
.statuses { margin-bottom: 18px }
.card-row {
  display: grid;
  grid-template-columns: minmax(195px, 1.4fr) 1fr 1fr minmax(245px, auto);
  gap: 16px;
  align-items: center;
  padding: 16px 18px;
  background: var(--md-sys-color-surface-container-low);
  border-radius: 24px;
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.card-row + .card-row { margin-top: 8px }
.card-row strong { font: var(--md-sys-typescale-title-medium-emphasized) }
.card-row .balance { font: var(--md-sys-typescale-title-large-emphasized); color: var(--md-sys-color-primary) }
.office-meta { margin-top: 4px }
.page-actions { justify-content: flex-end; gap: 2px }
.page-actions .is-text { padding-inline: 8px }
@container (width < 830px) {
  .card-row { grid-template-columns: repeat(2, minmax(0, 1fr)) }
  .page-actions { justify-content: flex-start }
}
@container (width < 520px) {
  .statuses { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)) }
  .statuses :deep(button) { padding-inline: 4px; border-radius: 10px }
  .statuses :deep(button[aria-pressed="true"]) { border-radius: 999px }
  .card-row { grid-template-columns: 1fr; gap: 10px }
  .page-actions:empty { display: none }
}
</style>
