<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { cardsApi, plansApi } from '@/api/cards'
import CardAlertTable from '@/components/CardAlertTable.vue'
import DataTable, { type Column } from '@/components/DataTable.vue'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { cardStatuses, cardTypes, externalPayments } from '@/types/enums'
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
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
const columns: Column<MemberCardVO>[] = [
  { key: 'cardNo', label: '卡号', width: 140 }, { key: 'memberId', label: '会员 ID', width: 75 },
  { key: 'cardType', label: '卡型', format: row => cardTypes[row.cardType] },
  { key: 'endDate', label: '到期日', format: row => row.endDate || '长期' },
  { key: 'remainingTimes', label: '剩余次数' }, { key: 'balance', label: '储值余额', format: row => money(row.balance) },
  { key: 'status', label: '状态', tags: cardStatuses },
]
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
  <PageHeading title="会员卡务" description="办理开卡与续费，跟进到期、余次和余额预警。">
    <template #actions><el-button type="primary" @click="openCard">办理开卡</el-button></template>
  </PageHeading>
  <section class="section-card">
    <div class="toolbar"><MemberPicker v-model="memberId" /><el-button :loading="loading || alertsLoading" @click="refresh">刷新</el-button></div>
    <el-tabs v-model="tab">
      <el-tab-pane label="会员卡" name="cards">
        <DataTable :rows="visible" :columns="columns" :loading="loading" :failed="failed" :action-width="214">
          <template #actions="{ row }">
            <el-button v-if="!['FROZEN', 'LOST'].includes(row.status)" text type="primary" @click="renew(row)">{{ row.cardType === 'STORED_VALUE' ? '充值' : '续费 / 加次' }}</el-button>
            <el-button v-if="row.status === 'ACTIVE'" text type="warning" @click="restrict(row, false)">冻结</el-button>
            <el-button v-if="row.status === 'FROZEN'" text type="primary" @click="unfreeze(row)">解冻</el-button>
            <el-button v-if="['ACTIVE', 'FROZEN'].includes(row.status)" text type="danger" @click="restrict(row, true)">挂失补卡</el-button>
          </template>
        </DataTable>
        <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
      </el-tab-pane>
      <el-tab-pane :label="'预警（' + (alerts?.length ?? 0) + '）'" name="alerts">
        <CardAlertTable :rows="alerts ?? []" :loading="alertsLoading" :failed="alertsFailed" show-member />
      </el-tab-pane>
    </el-tabs>
  </section>
</template>
