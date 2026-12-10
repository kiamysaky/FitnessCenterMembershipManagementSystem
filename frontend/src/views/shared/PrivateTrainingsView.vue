<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { coachesApi, trainingsApi } from '@/api/coaching'
import { cardsApi } from '@/api/cards'
import DataTable, { type Column } from '@/components/DataTable.vue'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { trainingStatuses } from '@/types/enums'
import type { PrivateTrainingFilter, PrivateTrainingRequest, TrainingCompleteRequest, TrainingRateRequest } from '@/types/requests'
import type { CoachVO, PrivateTrainingVO } from '@/types/responses'
import { isUpcoming, money, timeLabel, today } from '@/utils/format'
import { choices, openForm, runAction, type Fields } from '@/utils/forms'
import { useLocalPage, usePage, useQuery } from '@/utils/query'

const auth = useAuthStore()
const isMember = auth.role === 'MEMBER'
const isCoach = auth.role === 'COACH'
const canManage = auth.isAdmin || isCoach
const filter = reactive<PrivateTrainingFilter>({})
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => trainingsApi.list({
  ...filter, status: filter.status || undefined, startDate: filter.startDate || undefined, endDate: filter.endDate || undefined, ...paging,
}), 10, !isCoach || auth.user?.coachId != null)
const { data: coaches, loading: coachesLoading, failed: coachesFailed } = useQuery(() => coachesApi.list(), !isCoach)
const activeCoaches = computed(() => (coaches.value ?? []).filter(row => row.status === 'ACTIVE'))
const coachPage = useLocalPage(activeCoaches, 6)
const coachPageNumber = coachPage.page
const coachCards = coachPage.visible
const columns: Column<PrivateTrainingVO>[] = [
  ...(!isMember ? [{ key: 'memberId', label: '会员 ID', width: 78 } as const] : []),
  ...(!isCoach ? [{ key: 'coachId', label: '教练', format: (row: PrivateTrainingVO) => coaches.value?.find(coach => coach.id === row.coachId)?.realName ?? row.coachId } as const] : []),
  { key: 'trainingDate', label: '训练日期' },
  { key: 'startTime', label: '训练时段', width: 120, format: row => timeLabel(row.startTime) + '–' + timeLabel(row.endTime) },
  { key: 'status', label: '状态', tags: trainingStatuses },
  { key: 'trainingGoal', label: '训练目标' }, { key: 'coachRemark', label: '训练备注', width: 145 },
  { key: 'rating', label: '评分', width: 72, format: row => row.rating == null ? '—' : row.rating + ' 星' },
  { key: 'reviewComment', label: '评价', width: 128 },
]
const coachOptions = (rows: readonly CoachVO[]) => rows.map(row => ({ value: row.id, label: row.realName ?? row.coachNo }))
const upcoming = (row: PrivateTrainingVO) => isUpcoming(row.trainingDate, row.startTime)
const canCancel = (row: PrivateTrainingVO) => (canManage || isMember) && ['PENDING', 'CONFIRMED'].includes(row.status) && upcoming(row)

function book(coachId?: number) {
  void runAction(async () => {
    const list = coaches.value ?? await coachesApi.list()
    const owner = auth.user?.memberId
    const packages = isMember && owner != null ? (await cardsApi.list()).filter(card =>
      card.cardType === 'PRIVATE_PACKAGE' && card.status === 'ACTIVE' && card.remainingTimes > 0,
    ) : []
    const fields: Fields<PrivateTrainingRequest> = [
      { name: 'coachId', label: '教练', type: 'select', options: coachOptions(list.filter(row => row.status === 'ACTIVE')), required: true },
      { name: 'trainingDate', label: '训练日期', type: 'date', required: true, earliest: today() },
      { name: 'startTime', label: '开始时间', type: 'time', required: true },
      { name: 'endTime', label: '结束时间', type: 'time', required: true },
      { name: 'trainingGoal', label: '训练目标', type: 'textarea', maxLength: 500 },
    ]
    if (!isMember) fields.unshift({ name: 'memberId', label: '会员', type: 'member', activeOnly: true, required: true, span: true })
    if (packages.length) fields.splice(fields.length - 1, 0, {
      name: 'cardId', label: '私教课包', type: 'select', placeholder: '自动匹配可用课包',
      options: packages.map(card => ({ value: card.id, label: card.cardNo + ' · 剩余 ' + card.remainingTimes + ' 次' })),
    })
    openForm<PrivateTrainingRequest>({
      title: '预约 1 对 1 私教', initial: { coachId, trainingDate: today() }, fields,
      validate(body) {
        if (body.startTime >= body.endTime) return '结束时间须晚于开始时间'
        if (!isUpcoming(body.trainingDate, body.startTime)) return '请选择尚未开始的训练时段'
      },
      async submit(body) { await trainingsApi.create(body); await search() },
      success: '预约已提交，等待教练确认',
    })
  })
}
function confirm(row: PrivateTrainingVO) {
  void runAction(async () => { await trainingsApi.confirm(row.id); await reload() }, { success: '私教预约已确认' })
}
function complete(row: PrivateTrainingVO) {
  openForm<TrainingCompleteRequest>({
    title: '完成私教核销', initial: {},
    fields: [{ name: 'coachRemark', label: '课后训练备注', type: 'textarea', required: true, maxLength: 1000 }],
    confirm: '确认已完成本次私教训练？核销将扣减课包 1 次。',
    async submit(body) { await trainingsApi.complete(row.id, body); await reload() },
  })
}
function cancel(row: PrivateTrainingVO) {
  void runAction(async () => { await trainingsApi.cancel(row.id); await reload() }, {
    confirm: '确认取消 ' + row.trainingDate + ' ' + timeLabel(row.startTime) + ' 的私教预约？', success: '预约已取消',
  })
}
function rate(row: PrivateTrainingVO) {
  openForm<TrainingRateRequest>({
    title: '评价私教课程', initial: { rating: 0 },
    fields: [
      { name: 'rating', label: '星级评分', type: 'rating', required: true, min: 1, max: 5, span: true },
      { name: 'reviewComment', label: '评价内容', type: 'textarea', maxLength: 500 },
    ],
    async submit(body) { await trainingsApi.rate(row.id, body); await reload() },
    success: '评价已提交',
  })
}
const detail = ref<PrivateTrainingVO>()
</script>
<template>
  <PageHeading :title="auth.isOffice ? '私教订单' : '我的私教'"
    :description="isMember ? '选择教练与训练时段，查看课后备注并评价已完成的课程。' : '跟进私教预约、确认、核销与评价。'">
    <template #actions><el-button v-if="!isCoach" type="primary" @click="book()">预约私教</el-button></template>
  </PageHeading>
  <section v-if="isMember" class="section-card" v-loading="coachesLoading">
    <h2 class="section-title">可预约教练</h2>
    <el-alert v-if="coachesFailed" title="教练列表加载失败" type="error" :closable="false" show-icon />
    <el-empty v-else-if="!activeCoaches.length" description="暂无可预约教练" :image-size="60" />
    <div class="card-grid">
      <article v-for="coach in coachCards" :key="coach.id" class="member-card">
        <div class="split"><h3>{{ coach.realName ?? coach.coachNo }}</h3><el-tag size="small" type="success">{{ coach.avgRating > 0 ? coach.avgRating + ' 星' : '暂无评分' }}</el-tag></div>
        <p>{{ coach.specialty }}</p><p v-if="coach.bio" class="muted">{{ coach.bio }}</p>
        <p v-if="coach.certification" class="muted">{{ coach.certification }}</p>
        <div class="split stack-gap"><strong>{{ money(coach.hourlyRate) }} / 课时</strong><el-button type="primary" plain @click="book(coach.id)">预约</el-button></div>
      </article>
    </div>
    <PagePager v-model="coachPageNumber" :total="activeCoaches.length" :page-size="coachPage.pageSize" />
  </section>
  <section class="section-card">
    <h2 v-if="isMember" class="section-title">我的预约记录</h2>
    <el-alert v-if="isCoach && auth.user?.coachId == null" title="当前账号未绑定教练档案" type="warning" :closable="false" show-icon />
    <form v-else class="toolbar" @submit.prevent="search">
      <MemberPicker v-if="auth.isOffice" v-model="filter.memberId" />
      <el-select v-if="auth.isOffice" v-model="filter.coachId" placeholder="全部教练" aria-label="筛选教练" clearable>
        <el-option v-for="item in coachOptions(coaches ?? [])" :key="item.value" v-bind="item" />
      </el-select>
      <el-select v-model="filter.status" placeholder="全部状态" aria-label="私教状态" clearable>
        <el-option v-for="item in choices(trainingStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <input v-model="filter.startDate" class="native-date" type="date" aria-label="训练开始日期" :max="filter.endDate" />
      <input v-model="filter.endDate" class="native-date" type="date" aria-label="训练结束日期" :min="filter.startDate" />
      <el-button native-type="submit" :loading="loading">查询</el-button>
    </form>
    <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" :action-width="192">
      <template #actions="{ row }">
        <el-button text type="primary" @click="detail = row">详情</el-button>
        <el-button v-if="canManage && row.status === 'PENDING' && upcoming(row)" text type="primary" @click="confirm(row)">确认</el-button>
        <el-button v-if="canManage && row.status === 'CONFIRMED'" text type="primary" @click="complete(row)">完成核销</el-button>
        <el-button v-if="canCancel(row)" text type="danger" @click="cancel(row)">取消</el-button>
        <el-button v-if="isMember && row.status === 'COMPLETED' && row.rating == null" text type="primary" @click="rate(row)">评价</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
  <el-dialog :model-value="Boolean(detail)" title="私教预约详情" width="min(560px, 94vw)" @update:model-value="!$event && (detail = undefined)">
    <template v-if="detail">
      <article class="record-item"><strong>{{ detail.trainingDate }} · {{ timeLabel(detail.startTime) }}–{{ timeLabel(detail.endTime) }}</strong><p>{{ trainingStatuses[detail.status] }}</p></article>
      <article class="record-item"><strong>训练目标</strong><p>{{ detail.trainingGoal || '暂无' }}</p></article>
      <article class="record-item"><strong>训练备注</strong><p>{{ detail.coachRemark || '暂无' }}</p></article>
      <article class="record-item"><strong>课程评价</strong><p>{{ detail.rating == null ? '暂无评价' : detail.rating + ' 星' }}</p><p v-if="detail.reviewComment">{{ detail.reviewComment }}</p></article>
    </template>
  </el-dialog>
</template>
