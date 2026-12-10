<script setup lang="ts">
import { reactive, ref } from 'vue'
import { financeApi } from '@/api/operations'
import DataTable, { type Column } from '@/components/DataTable.vue'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { paymentMethods, transactionStatuses, transactionTypes } from '@/types/enums'
import type { ConsumeRequest, ReasonRequest, TransactionSearchRequest } from '@/types/requests'
import type { TransactionVO } from '@/types/responses'
import { money, timestamp } from '@/utils/format'
import { amountRule, choices, idRule, openForm, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const auth = useAuthStore()
const form = reactive<TransactionSearchRequest>({})
const applied = ref<TransactionSearchRequest>({})
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => financeApi.list({ ...applied.value, ...paging }))
const columns: Column<TransactionVO>[] = [
  { key: 'txNo', label: '流水号', width: 171 },
  ...(auth.isOffice ? [{ key: 'memberId', label: '会员 ID', width: 78 } as const] : []),
  { key: 'txType', label: '交易类型', width: 138, format: row => transactionTypes[row.txType] },
  { key: 'amount', label: '金额', format: row => (row.txType === 'REFUND' ? '−' : '') + money(row.amount) },
  { key: 'paymentMethod', label: '支付方式', format: row => paymentMethods[row.paymentMethod] },
  { key: 'status', label: '状态', tags: transactionStatuses }, { key: 'itemDesc', label: '项目 / 说明', width: 120 },
  { key: 'createdAt', label: '交易时间', width: 147, format: row => timestamp(row.createdAt) },
]
function applyFilters() {
  applied.value = {
    ...form, txType: form.txType || undefined, status: form.status || undefined, paymentMethod: form.paymentMethod || undefined,
    startDate: form.startDate || undefined, endDate: form.endDate || undefined,
  }
  void search()
}
function consume() {
  openForm<ConsumeRequest>({
    title: '登记消费收银', initial: { memberId: form.memberId, paymentMethod: 'CARD_BALANCE' },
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
  <PageHeading :title="auth.isOffice ? '收银与财务' : '消费账单'"
    :description="auth.isOffice ? '登记储值、商品和器材消费，查询并导出财务流水。' : '查询开卡、续费、消费和退款记录。'">
    <template v-if="auth.isOffice" #actions>
      <el-button @click="runAction(() => financeApi.exportCsv(applied))">导出财务 CSV</el-button>
      <el-button type="primary" @click="consume">登记消费</el-button>
    </template>
  </PageHeading>
  <section class="section-card">
    <form class="toolbar" @submit.prevent="applyFilters">
      <MemberPicker v-if="auth.isOffice" v-model="form.memberId" />
      <el-select v-model="form.txType" class="compact" placeholder="全部交易类型" aria-label="交易类型" clearable>
        <el-option v-for="item in choices(transactionTypes)" :key="item.value" v-bind="item" />
      </el-select>
      <el-select v-model="form.paymentMethod" class="compact" placeholder="全部支付方式" aria-label="支付方式" clearable>
        <el-option v-for="item in choices(paymentMethods)" :key="item.value" v-bind="item" />
      </el-select>
      <el-select v-model="form.status" class="compact" placeholder="全部状态" aria-label="交易状态" clearable>
        <el-option v-for="item in choices(transactionStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <input v-model="form.startDate" class="native-date" type="date" aria-label="交易起始日期" :max="form.endDate" />
      <input v-model="form.endDate" class="native-date" type="date" aria-label="交易截止日期" :min="form.startDate" />
      <el-button native-type="submit" :loading="loading">查询</el-button>
    </form>
    <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" :action-width="106">
      <template v-if="auth.isAdmin" #actions="{ row }">
        <el-button v-if="row.status === 'SUCCESS' && row.txType !== 'REFUND'" text type="danger" @click="refund(row)">审批退款</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
</template>
