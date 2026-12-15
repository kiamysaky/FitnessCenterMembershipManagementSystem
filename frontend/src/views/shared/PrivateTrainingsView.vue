<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { coachesApi, trainingsApi } from '@/api/coaching'
import { Calendar, Search, StarFilled } from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import { statusOptions } from '@/views/office/filters'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
import TrainingActions from './TrainingActions.vue'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { trainingStatuses, type TrainingStatus } from '@/types/enums'
import type { PrivateTrainingFilter, PrivateTrainingRequest } from '@/types/requests'
import type { CoachVO, PrivateTrainingVO } from '@/types/responses'
import { isUpcoming, timeLabel, today } from '@/utils/format'
import { openForm, runAction, type Fields } from '@/utils/forms'
import { usePage, useQuery } from '@/utils/query'

const status = ref<TrainingStatus | ''>('')
const statuses = statusOptions(trainingStatuses)
const filter = reactive<PrivateTrainingFilter>({})
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => trainingsApi.list({
  ...filter, status: status.value || undefined, startDate: filter.startDate || undefined, endDate: filter.endDate || undefined, ...paging,
}))
watch(status, search)
const { data: coaches } = useQuery(() => coachesApi.list())
const coachNames = computed(() => new Map(coaches.value?.map(row => [row.id, row.realName ?? row.coachNo])))
const coachOptions = (rows: readonly CoachVO[]) => rows.map(row => ({ value: row.id, label: row.realName ?? row.coachNo }))
function book() {
  void runAction(async () => {
    const list = coaches.value ?? await coachesApi.list()
    const fields: Fields<PrivateTrainingRequest> = [
      { name: 'memberId', label: '会员', type: 'member', activeOnly: true, required: true, span: true },
      { name: 'coachId', label: '教练', type: 'select', options: coachOptions(list.filter(row => row.status === 'ACTIVE')), required: true },
      { name: 'trainingDate', label: '训练日期', type: 'date', required: true, earliest: today() },
      { name: 'startTime', label: '开始时间', type: 'time', required: true },
      { name: 'endTime', label: '结束时间', type: 'time', required: true },
      { name: 'trainingGoal', label: '训练目标', type: 'textarea', maxLength: 500 },
    ]
    openForm<PrivateTrainingRequest>({
      title: '预约 1 对 1 私教', submitLabel: '提交预约', initial: { trainingDate: today() }, fields,
      validate(body) {
        if (body.startTime >= body.endTime) return '结束时间须晚于开始时间'
        if (!isUpcoming(body.trainingDate, body.startTime)) return '请选择尚未开始的训练时段'
      },
      async submit(body) { await trainingsApi.create(body); await search() },
      success: '预约已提交，等待教练确认',
    })
  })
}
const detail = ref<PrivateTrainingVO>()
</script>

<template>
  <PageHeading title="私教订单" eyebrow="Personal training" description="查看 1 对 1 训练日程、核销状态与课后评价。">
    <template #actions><el-button type="primary" :icon="Calendar" @click="book">预约私教</el-button></template>
  </PageHeading>
  <section class="section-card office-panel">
    <div class="toolbar">
      <M3ConnectedGroup v-model="status" :options="statuses" aria-label="私教状态" />
    </div>
    <form class="toolbar" @submit.prevent="search">
      <MemberPicker v-model="filter.memberId" />
      <el-select v-model="filter.coachId" placeholder="全部教练" aria-label="筛选教练" clearable>
        <el-option v-for="item in coachOptions(coaches ?? [])" :key="item.value" v-bind="item" />
      </el-select>
      <input v-model="filter.startDate" class="native-date" type="date" aria-label="训练开始日期" :max="filter.endDate" />
      <input v-model="filter.endDate" class="native-date" type="date" aria-label="训练结束日期" :min="filter.startDate" />
      <el-button native-type="submit" :icon="Search" :loading="loading">查询</el-button>
    </form>
    <OfficeRecords :loading="loading" :failed="failed" :empty="!data?.records.length" empty-text="暂无私教预约" @retry="reload">
      <article v-for="row in data?.records" :key="row.id" class="record-item booking">
        <header>
          <span>{{ row.trainingDate }}</span>
          <strong>{{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }}</strong>
          <el-tag :type="row.status === 'PENDING' ? 'warning' : row.status === 'CANCELLED' ? 'info' : 'success'">{{ trainingStatuses[row.status] }}</el-tag>
        </header>
        <div class="body">
          <div class="page-actions">
            <b>{{ coachNames.get(row.coachId) ?? '教练 ID ' + row.coachId }}</b>
            <span>会员 ID {{ row.memberId }}</span>
            <div v-if="row.rating != null" class="office-label">
              <M3ShapeBadge shape="Sunny" variant="warning" :size="42" aria-hidden="true"><StarFilled /></M3ShapeBadge>
              <b>{{ row.rating }} 星</b>
            </div>
          </div>
          <p v-if="row.trainingGoal">目标 · {{ row.trainingGoal }}</p>
          <p v-if="row.coachRemark">备注 · {{ row.coachRemark }}</p>
          <p v-if="row.reviewComment">评价 · {{ row.reviewComment }}</p>
        </div>
        <div class="page-actions">
          <el-button @click="detail = row">详情</el-button>
          <TrainingActions :row="row" :reload="reload" />
        </div>
      </article>
    </OfficeRecords>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
  <el-dialog :model-value="Boolean(detail)" title="私教预约详情" width="min(560px, 94vw)" @update:model-value="!$event && (detail = undefined)">
    <template v-if="detail">
      <article class="record-item"><strong>{{ detail.trainingDate }} · {{ timeLabel(detail.startTime) }}–{{ timeLabel(detail.endTime) }}</strong><p>{{ trainingStatuses[detail.status] }}</p></article>
      <article class="record-item"><strong>训练目标</strong><p>{{ detail.trainingGoal || '暂无' }}</p></article>
      <article class="record-item"><strong>训练备注</strong><p>{{ detail.coachRemark || '暂无' }}</p></article>
      <article class="record-item">
        <div class="office-label">
          <strong>课程评价</strong>
          <M3ShapeBadge v-if="detail.rating != null" shape="Sunny" variant="warning" :size="54">{{ detail.rating }}★</M3ShapeBadge>
          <span v-else>暂无评价</span>
        </div>
        <p v-if="detail.reviewComment">{{ detail.reviewComment }}</p>
      </article>
    </template>
  </el-dialog>
</template>

<style scoped>
.booking { display: flex; align-items: center; gap: 16px; flex-wrap: wrap; border-radius: 28px }
.booking header { background: var(--panel); border-radius: 20px; padding: 12px 16px; font-variant-numeric: tabular-nums }
.booking header strong { display: block; font: var(--md-sys-typescale-title-large-emphasized); letter-spacing: -.03em; margin: 2px 0 6px }
.body { flex: 1 1 200px; min-width: 0 }
.body p { margin-bottom: 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden }
.booking > .page-actions { gap: 6px }
@container (width < 440px) {
  .booking header { width: 100% }
  .booking .el-button { padding-inline: 12px }
}
</style>
