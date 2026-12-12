<script setup lang="ts">
import { computed, ref } from 'vue'
import { Calendar, Clock, Medal, Plus, Tickets, User, Wallet } from '@element-plus/icons-vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import OfficeRecords from './OfficeRecords.vue'
import PlanActions from './PlanActions.vue'
import { views } from './filters'
import { plansApi } from '@/api/cards'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { cardTypes, planStatuses, type CardType, type PlanStatus } from '@/types/enums'
import type { CardPlanRequest } from '@/types/requests'
import type { CardPlanVO } from '@/types/responses'
import { money } from '@/utils/format'
import { amountRule, choices, openForm } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

const view = ref('grid')
const badges = {
  TIMES: { shape: 'Slanted', icon: Tickets, variant: 'tonal' },
  MONTHLY: { shape: 'Arch', icon: Calendar, variant: 'primary' },
  QUARTERLY: { shape: 'Cookie6Sided', icon: Clock, variant: 'tertiary' },
  YEARLY: { shape: 'Sunny', icon: Medal, variant: 'warning' },
  STORED_VALUE: { shape: 'Squircle', icon: Wallet, variant: 'tonal' },
  PRIVATE_PACKAGE: { shape: 'Clover4Leaf', icon: User, variant: 'tertiary' },
} as const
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
</script>
<template>
  <PageHeading title="卡种套餐" eyebrow="Membership plans" description="查看套餐售价、有效期与可用权益。">
    <template #actions>
      <el-button v-if="auth.isAdmin" :icon="Plus" type="primary" @click="edit()">新建套餐</el-button>
    </template>
  </PageHeading>
  <section class="section-card office-panel">
    <div class="toolbar">
      <div class="page-actions">
        <el-select v-model="type" aria-label="筛选卡型" placeholder="全部卡型" class="compact" clearable>
          <el-option v-for="item in choices(cardTypes)" :key="item.value" v-bind="item" />
        </el-select>
        <el-select v-model="status" aria-label="销售状态" placeholder="全部状态" class="compact" clearable>
          <el-option v-for="item in choices(planStatuses)" :key="item.value" v-bind="item" />
        </el-select>
        <el-button :loading="loading" @click="page = 1; reload()">查询</el-button>
      </div>
      <M3ConnectedGroup v-model="view" aria-label="套餐视图" :options="views" />
    </div>
    <OfficeRecords v-if="view === 'grid'" :loading="loading" :failed="failed" :empty="!rows.length" empty-text="暂无匹配套餐" @retry="reload">
      <div class="office-grid">
        <article v-for="row in visible" :key="row.id" class="office-tile" :class="{ available: row.status === 'ON_SALE' }">
          <header class="split">
            <div class="office-label">
              <M3ShapeBadge :shape="badges[row.cardType].shape" :variant="badges[row.cardType].variant" :size="52" aria-hidden="true">
                <component :is="badges[row.cardType].icon" />
              </M3ShapeBadge>
              <div><strong>{{ cardTypes[row.cardType] }}</strong><small>{{ row.planCode }}</small></div>
            </div>
            <el-tag :type="row.status === 'ON_SALE' ? 'success' : 'info'">{{ planStatuses[row.status] }}</el-tag>
          </header>
          <div><h2>{{ row.planName }}</h2><strong class="price">{{ money(row.price) }}</strong></div>
          <div class="office-chips">
            <span>{{ row.durationDays ? row.durationDays + ' 天有效' : '长期有效' }}</span>
            <span v-if="countPlans.has(row.cardType)">{{ row.totalTimes }} 次</span>
            <span v-if="row.cardType === 'STORED_VALUE'">初始余额 {{ money(row.initialBalance) }}</span>
          </div>
          <p v-if="row.description">{{ row.description }}</p>
          <footer v-if="auth.isAdmin" class="page-actions">
            <PlanActions :plan="row" @edit="edit" @changed="reload" />
          </footer>
        </article>
      </div>
    </OfficeRecords>
    <DataTable v-else :rows="visible" :columns="columns" :loading="loading" :failed="failed" :action-width="160">
      <template v-if="auth.isAdmin" #actions="{ row }"><PlanActions :plan="row" @edit="edit" @changed="reload" /></template>
    </DataTable>
    <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
  </section>
</template>

<style scoped>
.price {
  display: block;
  margin-top: 6px;
  font: var(--md-sys-typescale-display-small-emphasized);
  font-size: clamp(26px, 4cqi, 36px);
  font-variant-numeric: tabular-nums;
  letter-spacing: -.04em;
  color: var(--muted);
}
.available .price { color: var(--md-sys-color-primary) }
@container (width < 560px) {
  .toolbar > .page-actions { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); width: 100% }
  .toolbar > .page-actions .el-button { grid-column: 1 / -1 }
  .toolbar .connected { order: -1 }
}
</style>
