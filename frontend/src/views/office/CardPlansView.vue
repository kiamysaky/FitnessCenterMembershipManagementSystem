<script setup lang="ts">
import { computed, ref } from 'vue'
import { plansApi } from '@/api/cards'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { cardTypes, planStatuses, type CardType, type PlanStatus } from '@/types/enums'
import type { CardPlanRequest } from '@/types/requests'
import type { CardPlanVO } from '@/types/responses'
import { money } from '@/utils/format'
import { amountRule, choices, openForm, runAction } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

const auth = useAuthStore()
const type = ref<CardType>()
const status = ref<PlanStatus>()
const { data, loading, failed, reload } = useQuery(() => plansApi.list({ cardType: type.value || undefined, status: status.value || undefined }))
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
const columns: Column<CardPlanVO>[] = [
  { key: 'planCode', label: '套餐编码' }, { key: 'planName', label: '套餐名称', width: 138 },
  { key: 'cardType', label: '卡型', format: row => cardTypes[row.cardType] },
  { key: 'price', label: '售价', format: row => money(row.price) },
  { key: 'durationDays', label: '有效天数', format: row => row.durationDays || '长期' },
  { key: 'totalTimes', label: '套餐次数' }, { key: 'initialBalance', label: '初始余额', format: row => money(row.initialBalance) },
  { key: 'status', label: '状态', tags: planStatuses },
]
const timePlans = new Set<CardType>(['MONTHLY', 'QUARTERLY', 'YEARLY'])
const countPlans = new Set<CardType>(['TIMES', 'PRIVATE_PACKAGE'])
function edit(row?: CardPlanVO) {
  openForm<CardPlanRequest>({
    title: row ? '编辑套餐' : '新建套餐',
    initial: row ? {
      planCode: row.planCode, planName: row.planName, cardType: row.cardType, price: row.price, durationDays: row.durationDays,
      totalTimes: row.totalTimes, initialBalance: row.initialBalance, description: row.description ?? '', status: row.status,
    } : { cardType: 'MONTHLY', durationDays: 30, totalTimes: 0, initialBalance: 0, status: 'ON_SALE' },
    fields: (body) => {
      const timed = body.cardType != null && timePlans.has(body.cardType)
      const counted = body.cardType != null && countPlans.has(body.cardType)
      return [
        { name: 'planCode', label: '套餐编码', required: true, maxLength: 40 },
        { name: 'planName', label: '套餐名称', required: true, maxLength: 80 },
        { name: 'cardType', label: '卡型', type: 'select', required: true, options: choices(cardTypes) },
        { name: 'price', label: '售价（元）', type: 'number', required: true, ...amountRule },
        { name: 'durationDays', label: timed ? '有效天数' : '有效天数（0 表示长期）', type: 'number', required: true, min: timed ? 1 : 0, precision: 0 },
        ...(counted ? [{ name: 'totalTimes', label: '套餐次数', type: 'number', required: true, min: 1, precision: 0 } as const] : []),
        ...(body.cardType === 'STORED_VALUE' ? [{ name: 'initialBalance', label: '初始余额（元）', type: 'number', required: true, ...amountRule } as const] : []),
        { name: 'status', label: '销售状态', type: 'select', required: true, options: choices(planStatuses) },
        { name: 'description', label: '说明', type: 'textarea', maxLength: 500 },
      ]
    },
    confirm: body => row?.status === 'ON_SALE' && body.status === 'OFF_SALE'
      ? '确认下架「' + row.planName + '」？下架后不可用于开卡或续费。' : '',
    async submit(body) {
      if (!countPlans.has(body.cardType)) body.totalTimes = 0
      if (body.cardType !== 'STORED_VALUE') body.initialBalance = 0
      if (row) await plansApi.update(row.id, body)
      else await plansApi.create(body)
      await reload()
    },
  })
}
function offSale(row: CardPlanVO) {
  void runAction(async () => { await plansApi.remove(row.id); await reload() }, {
    confirm: '确认下架「' + row.planName + '」？下架后不可用于开卡或续费。', success: '套餐已下架',
  })
}
</script>
<template>
  <PageHeading title="卡种套餐" description="查看次卡、期限卡、储值卡和私教课包的销售配置。">
    <template #actions><el-button v-if="auth.isAdmin" type="primary" @click="edit()">新建套餐</el-button></template>
  </PageHeading>
  <section class="section-card">
    <div class="toolbar">
      <el-select v-model="type" aria-label="筛选卡型" placeholder="全部卡型" clearable>
        <el-option v-for="item in choices(cardTypes)" :key="item.value" v-bind="item" />
      </el-select>
      <el-select v-model="status" aria-label="销售状态" placeholder="全部状态" clearable>
        <el-option v-for="item in choices(planStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <el-button :loading="loading" @click="reload">查询</el-button>
    </div>
    <DataTable :rows="visible" :columns="columns" :loading="loading" :failed="failed">
      <template v-if="auth.isAdmin" #actions="{ row }">
        <el-button text type="primary" @click="edit(row)">编辑</el-button>
        <el-button v-if="row.status === 'ON_SALE'" text type="danger" @click="offSale(row)">下架</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
  </section>
</template>
