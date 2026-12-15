<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { Download, Search, Wallet } from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import { statusOptions } from '@/views/office/filters'
import { financeApi } from '@/api/operations'
import DataTable, { type Column } from '@/components/DataTable.vue'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { paymentMethods, transactionStatuses, transactionTypes, type TransactionType } from '@/types/enums'
import type { ConsumeRequest, ReasonRequest, TransactionSearchRequest } from '@/types/requests'
import type { TransactionVO } from '@/types/responses'
import { money, timestamp } from '@/utils/format'
import { amountRule, choices, idRule, openForm, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const auth = useAuthStore()
const types = statusOptions(transactionTypes, '全部交易')
const type = ref<TransactionType | ''>('')
watch(type, applyFilters)
const form = reactive<TransactionSearchRequest>({})
const applied = ref<TransactionSearchRequest>({})
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => financeApi.list({ ...applied.value, ...paging }))
const columns: Column<TransactionVO>[] = [
  { key: 'txNo', label: '流水号', width: 171 },
  { key: 'memberId', label: '会员 ID', width: 78 },
  { key: 'txType', label: '交易类型', width: 138, format: row => transactionTypes[row.txType] },
  { key: 'amount', label: '金额', width: 132, custom: true },
  { key: 'paymentMethod', label: '支付方式', format: row => paymentMethods[row.paymentMethod] },
  { key: 'status', label: '状态', tags: transactionStatuses }, { key: 'itemDesc', label: '项目 / 说明', width: 120 },
  { key: 'createdAt', label: '交易时间', width: 147, format: row => timestamp(row.createdAt) },
]
function applyFilters() {
  applied.value = {
    ...form, txType: type.value || undefined, status: form.status || undefined, paymentMethod: form.paymentMethod || undefined,
    startDate: form.startDate || undefined, endDate: form.endDate || undefined,
  }
  void search()
}
function consume() {
  openForm<ConsumeRequest>({
    title: '登记消费收银', submitLabel: '确认收银', initial: { memberId: form.memberId, paymentMethod: 'CARD_BALANCE' },
    fields: body => [
      { name: 'memberId', label: '会员', type: 'member', activeOnly: true, required: true, span: true },
      { name: 'paymentMethod', label: '支付方式', type: 'select', options: choices(paymentMethods), required: true },
      { name: 'amount', label: '消费金额（元）', type: 'number', required: true, ...amountRule },
      ...(body.paymentMethod === 'CARD_BALANCE' ? [{ name: 'cardId', label: '指定储值卡 ID', ...idRule, placeholder: '留空自动匹配储值卡', span: true } as const] : []),
      { name: 'itemDesc', label: '商品、器材或消费项目', type: 'textarea', required: true, maxLength: 500 },
    ],
    confirm: body => '确认以' + paymentMethods[body.paymentMethod] + '结算 ' + money(body.amount) + '？',
    async submit(body) {
      const stored = body.paymentMethod === 'CARD_BALANCE'
      await financeApi.consume({ ...body, txType: stored ? 'STORED_CONSUME' : 'GOODS_RENTAL', cardId: stored ? body.cardId : undefined })
      await reload()
    },
    success: '消费已登记',
  })
}
function refund(row: TransactionVO) {
  openForm<ReasonRequest>({
    title: '审批退款', initial: {},
    fields: [{ name: 'reason', label: '退款原因', type: 'textarea', maxLength: 500 }],
    submitLabel: '审批退款',
    confirm: '确认对流水 ' + row.txNo + ' 退款 ' + money(row.amount) + '？' +
      (row.paymentMethod === 'CARD_BALANCE' ? '款项将回冲至储值卡。' : '系统将登记退款流水，请按原支付方式退还款项。'),
    async submit(body) { await financeApi.refund(row.id, body); await reload() },
    success: '退款已登记',
  })
}
</script>

<template>
  <PageHeading title="收银与财务" eyebrow="Transactions" description="登记储值、商品和器材消费，按查询条件导出财务流水。">
    <template #actions>
      <el-button :icon="Download" @click="runAction(() => financeApi.exportCsv(applied))">导出财务 CSV</el-button>
      <el-button :icon="Wallet" type="primary" @click="consume">登记消费</el-button>
    </template>
  </PageHeading>
  <section class="section-card office-panel">
    <div class="toolbar">
      <M3ConnectedGroup v-model="type" :options="types" aria-label="交易类型" />
    </div>
    <form class="toolbar" @submit.prevent="applyFilters">
      <MemberPicker v-model="form.memberId" />
      <el-select v-model="form.paymentMethod" class="compact" placeholder="全部支付方式" aria-label="支付方式" clearable>
        <el-option v-for="item in choices(paymentMethods)" :key="item.value" v-bind="item" />
      </el-select>
      <el-select v-model="form.status" class="compact" placeholder="全部状态" aria-label="交易状态" clearable>
        <el-option v-for="item in choices(transactionStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <input v-model="form.startDate" class="native-date" type="date" aria-label="交易起始日期" :max="form.endDate" />
      <input v-model="form.endDate" class="native-date" type="date" aria-label="交易截止日期" :min="form.startDate" />
      <el-button :icon="Search" type="primary" native-type="submit" :loading="loading">查询</el-button>
    </form>
    <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" :action-width="106">
      <template #custom="{ row }">
        <strong class="amount" :class="{ refund: row.txType === 'REFUND' }">{{ row.txType === 'REFUND' ? '−' : '' }}{{ money(row.amount) }}</strong>
      </template>
      <template v-if="auth.isAdmin" #actions="{ row }">
        <el-button v-if="row.status === 'SUCCESS' && row.txType !== 'REFUND'" text type="danger" @click="refund(row)">审批退款</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
</template>

<style scoped>
.amount { font-variant-numeric: tabular-nums; white-space: nowrap }
.refund { color: var(--md-sys-color-success) }
</style>
