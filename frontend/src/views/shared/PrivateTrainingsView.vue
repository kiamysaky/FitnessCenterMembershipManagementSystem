<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { coachesApi, trainingsApi } from '@/api/coaching'
import { cardsApi } from '@/api/cards'
import { Calendar, Search, StarFilled } from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import { statusOptions } from '@/views/office/filters'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
import TrainingActions from './TrainingActions.vue'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { trainingStatuses, type TrainingStatus } from '@/types/enums'
import type { PrivateTrainingFilter, PrivateTrainingRequest } from '@/types/requests'
import type { CoachVO, PrivateTrainingVO } from '@/types/responses'
import { isUpcoming, money, timeLabel, today } from '@/utils/format'
import { openForm, runAction, type Fields } from '@/utils/forms'
import { useLocalPage, usePage, useQuery } from '@/utils/query'

const auth = useAuthStore()
const isMember = auth.role === 'MEMBER'
const isCoach = auth.role === 'COACH'
const status = ref<TrainingStatus | ''>('')
const statuses = statusOptions(trainingStatuses)
const linked = !isCoach || auth.user?.coachId != null
const filter = reactive<PrivateTrainingFilter>({})
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => trainingsApi.list({
  ...filter, status: status.value || undefined, startDate: filter.startDate || undefined, endDate: filter.endDate || undefined, ...paging,
}), 10, linked)
watch(status, () => { if (linked) void search() })
const { data: coaches, loading: coachesLoading, failed: coachesFailed, reload: reloadCoaches } = useQuery(() => coachesApi.list(), !isCoach)
const activeCoaches = computed(() => (coaches.value ?? []).filter(row => row.status === 'ACTIVE'))
const coachPage = useLocalPage(activeCoaches, 6)
const coachPageNumber = coachPage.page
const coachCards = coachPage.visible
const coachNames = computed(() => new Map(coaches.value?.map(row => [row.id, row.realName ?? row.coachNo])))
const coachOptions = (rows: readonly CoachVO[]) => rows.map(row => ({ value: row.id, label: row.realName ?? row.coachNo }))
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
      title: '预约 1 对 1 私教', submitLabel: '提交预约', initial: { coachId, trainingDate: today() }, fields,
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
  <PageHeading :title="auth.isOffice ? '私教订单' : '我的私教'" eyebrow="Personal training"
    :description="isMember ? '选择教练与训练时段，查看课后备注并评价已完成的课程。' : '查看 1 对 1 训练日程、核销状态与课后评价。'">
    <template #actions><el-button v-if="!isCoach" type="primary" :icon="Calendar" @click="book()">预约私教</el-button></template>
  </PageHeading>
  <section v-if="isMember" class="section-card office-panel">
    <h2 class="section-title">可预约教练</h2>
    <OfficeRecords :failed="coachesFailed" :loading="coachesLoading" :empty="!activeCoaches.length" empty-text="暂无可预约教练" @retry="reloadCoaches">
      <div class="office-grid">
        <article v-for="coach in coachCards" :key="coach.id" class="office-tile">
          <header class="split">
            <h2>{{ coach.realName ?? coach.coachNo }}</h2>
            <div class="office-label">
              <M3ShapeBadge shape="Sunny" :variant="coach.avgRating > 0 ? 'warning' : 'surface'" :size="50" aria-hidden="true"><StarFilled /></M3ShapeBadge>
              <strong>{{ coach.avgRating > 0 ? coach.avgRating + ' 星' : '暂无评分' }}</strong>
            </div>
          </header>
          <div class="office-chips"><span>{{ coach.specialty }}</span></div>
          <p v-if="coach.bio">{{ coach.bio }}</p>
          <small v-if="coach.certification">{{ coach.certification }}</small>
          <footer class="split">
            <strong>{{ money(coach.hourlyRate) }} / 课时</strong>
            <el-button type="primary" :icon="Calendar" @click="book(coach.id)">预约</el-button>
          </footer>
        </article>
      </div>
    </OfficeRecords>
    <PagePager v-model="coachPageNumber" :total="activeCoaches.length" :page-size="coachPage.pageSize" />
  </section>
  <section class="section-card office-panel">
    <h2 v-if="isMember" class="section-title">我的预约记录</h2>
    <el-alert v-if="!linked" title="当前账号未绑定教练档案" type="warning" :closable="false" show-icon />
    <template v-else>
      <div class="toolbar">
        <M3ConnectedGroup v-model="status" :options="statuses" aria-label="私教状态" />
      </div>
      <form class="toolbar" @submit.prevent="search">
        <MemberPicker v-if="auth.isOffice" v-model="filter.memberId" />
        <el-select v-if="auth.isOffice" v-model="filter.coachId" placeholder="全部教练" aria-label="筛选教练" clearable>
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
              <b v-if="!isCoach">{{ coachNames.get(row.coachId) ?? '教练 ID ' + row.coachId }}</b>
              <span v-if="!isMember">会员 ID {{ row.memberId }}</span>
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
    </template>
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
