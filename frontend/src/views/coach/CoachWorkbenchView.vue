<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { coachesApi } from '@/api/coaching'
import { announcementsApi } from '@/api/community'
import AnnouncementList from '@/components/AnnouncementList.vue'
import { ArrowLeft, ArrowRight, Refresh, StarFilled } from '@element-plus/icons-vue'
import BookingRoster from '@/components/BookingRoster.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3PolygonButton from '@/components/m3/M3PolygonButton.vue'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
import TrainingActions from '@/views/shared/TrainingActions.vue'
import { useAuthStore } from '@/stores/auth'
import { scheduleStatuses, trainingStatuses } from '@/types/enums'
import { addDays, monday, timeLabel, today } from '@/utils/format'
import { useQuery } from '@/utils/query'

const auth = useAuthStore()
const linked = auth.user?.coachId != null
const week = ref(monday())
const month = ref(today().slice(0, 7))
const { data, failed, loading, reload } = useQuery(() => coachesApi.summary({
  weekStart: week.value, month: month.value || today().slice(0, 7),
}), linked)
watch([week, month], () => { if (linked) void reload() })
const { data: announcements, loading: noticesLoading, failed: noticesFailed } = useQuery(() => announcementsApi.list({ status: 'PUBLISHED', pageSize: 3 }))
const tab = ref('group')
const tabs = [{ value: 'group', label: '团课排班' }, { value: 'private', label: '私教 1 对 1' }]
const rosterOpen = ref(false)
const scheduleId = ref<number>()
const schedule = computed(() => data.value?.courseSchedules.find(row => row.id === scheduleId.value))
const students = computed(() => new Map(data.value?.students.map(row => [row.id, row.realName])))
const monthly = computed(() => failed.value || loading.value ? undefined : data.value)
const stats = computed(() => [
  { label: '团课完成', value: monthly.value?.completedGroupLessons, unit: '节' },
  { label: '私教完成', value: monthly.value?.completedPrivateLessons, unit: '节' },
  { label: '服务学员', value: monthly.value?.studentVisits, unit: '人次' },
])
function roster(id: number) {
  scheduleId.value = id
  rosterOpen.value = true
}
</script>

<template>
  <header class="office-hero performance" :aria-busy="loading">
    <div class="split">
      <div><span class="eyebrow">Coach · {{ auth.user?.realName }}</span><h1>教练工作台</h1></div>
      <div v-if="linked" class="page-actions month">
        <label for="performance-month">业绩月份</label>
        <input id="performance-month" v-model="month" class="native-date" type="month" @change="month ||= today().slice(0, 7)" />
        <M3PolygonButton variant="primary" aria-label="刷新工作台" title="刷新工作台" :disabled="loading" @click="reload"><Refresh /></M3PolygonButton>
      </div>
    </div>
    <el-alert v-if="!linked" type="warning" title="当前账号未绑定教练档案" show-icon :closable="false" />
    <div v-else class="stats">
      <div v-for="item in stats" :key="item.label">
        <span>{{ item.label }}</span>
        <div><strong>{{ item.value ?? '—' }}</strong> {{ item.unit }}</div>
      </div>
      <div class="score">
        <M3ShapeBadge shape="Sunny" variant="warning" :size="78" aria-hidden="true"><StarFilled /></M3ShapeBadge>
        <div><span>月均评分</span><div><strong>{{ monthly?.monthlyAvgRating ?? '—' }}</strong> 星</div></div>
      </div>
    </div>
  </header>
  <section v-if="linked" class="section-card office-panel">
    <div class="toolbar split">
      <M3ConnectedGroup v-model="tab" :options="tabs" aria-label="排班类型" />
      <div class="week-control">
        <M3PolygonButton aria-label="上一周" title="上一周" @click="week = addDays(week, -7)"><ArrowLeft /></M3PolygonButton>
        <strong><time>{{ week }}</time> 至 <time>{{ addDays(week, 6) }}</time></strong>
        <M3PolygonButton aria-label="下一周" title="下一周" @click="week = addDays(week, 7)"><ArrowRight /></M3PolygonButton>
      </div>
    </div>
    <div class="split toolbar">
      <el-button @click="week = monday()">回到本周</el-button>
      <RouterLink v-if="tab === 'group'" to="/coach/schedules">全部团课名单</RouterLink>
      <RouterLink v-else to="/coach/private-trainings">全部私教预约</RouterLink>
    </div>
    <OfficeRecords :loading="loading" :failed="failed" @retry="reload"
      :empty="tab === 'group' ? !data?.courseSchedules.length : !data?.privateTrainings.length"
      :empty-text="tab === 'group' ? '本周暂无团课' : '本周暂无私教'">
      <template v-if="tab === 'group'">
        <article v-for="row in data?.courseSchedules" :key="row.id" class="agenda">
          <div class="slot"><time>{{ row.scheduleDate }}</time><strong>{{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }}</strong></div>
          <div class="lesson">
            <h2>{{ row.courseName }}</h2>
            <p>{{ row.roomName }} · 已预约 {{ row.bookedCount }} 人 · 已签到 {{ row.checkedInCount }} 人</p>
          </div>
          <el-tag :type="row.status === 'CANCELLED' ? 'danger' : 'info'">{{ scheduleStatuses[row.status] }}</el-tag>
          <el-button @click="roster(row.id)">{{ row.status === 'CANCELLED' ? '查看名单' : '名单与签到核销' }}</el-button>
        </article>
      </template>
      <template v-else>
        <article v-for="row in data?.privateTrainings" :key="row.id" class="agenda">
          <div class="slot"><time>{{ row.trainingDate }}</time><strong>{{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }}</strong></div>
          <div class="lesson">
            <h2>{{ students.get(row.memberId) ?? '会员 ' + row.memberId }}</h2>
            <p v-if="row.trainingGoal">{{ row.trainingGoal }}</p>
            <p v-if="row.coachRemark">训练备注 · {{ row.coachRemark }}</p>
          </div>
          <el-tag :type="row.status === 'PENDING' ? 'warning' : row.status === 'CANCELLED' ? 'info' : 'success'">{{ trainingStatuses[row.status] }}</el-tag>
          <div class="page-actions"><TrainingActions :row="row" :reload="reload" /></div>
        </article>
      </template>
    </OfficeRecords>
  </section>
  <section class="section-card portal-news">
    <div class="split"><h2 class="section-title">场馆公告</h2><RouterLink to="/coach/notices">全部公告</RouterLink></div>
    <AnnouncementList expressive :rows="announcements?.records ?? []" :loading="noticesLoading" :failed="noticesFailed" />
  </section>
  <el-drawer v-model="rosterOpen" class="office-drawer" :title="schedule?.courseName + ' · 预约与候补'" size="min(890px, 96vw)" destroy-on-close>
    <BookingRoster v-if="schedule" :key="schedule.id" :schedule="schedule" @changed="reload" />
  </el-drawer>
</template>

<style scoped>
.performance { display: grid; grid-template-columns: minmax(0, 1fr); container-type: inline-size }
.stats { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px }
.stats > div {
  padding: 14px 18px;
  border-radius: 24px;
  background: color-mix(in srgb, var(--panel) 68%, transparent);
  font: var(--md-sys-typescale-label-large-emphasized);
}
.stats strong { font: var(--md-sys-typescale-display-small-emphasized); font-variant-numeric: tabular-nums }
.stats .score { display: flex; align-items: center; justify-content: center; padding: 8px; background: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.week-control { display: grid; grid-template-columns: auto minmax(0, 1fr) auto; text-align: center; max-width: 100% }
.week-control time { white-space: nowrap }
.agenda { display: flex; flex-wrap: wrap; gap: 16px; align-items: center; padding: 14px; background: var(--md-sys-color-surface-container-low); border-radius: 28px }
.agenda + .agenda { margin-top: 10px }
.slot { padding: 12px 16px; border-radius: 20px; background: var(--md-sys-color-secondary-container); color: var(--md-sys-color-on-secondary-container) }
.slot strong { display: block; font: var(--md-sys-typescale-title-large-emphasized); letter-spacing: -.03em }
.lesson { flex: 1 1 195px; overflow-wrap: anywhere }
.lesson h2 { font: var(--md-sys-typescale-title-medium-emphasized) }
.lesson p { margin-top: 4px; color: var(--muted) }
@container (width < 755px) {
  .stats { grid-template-columns: repeat(2, minmax(0, 1fr)) }
}
@container (width < 420px) {
  .month { display: grid; grid-template-columns: minmax(0, 1fr) auto; width: 100%; gap: 4px }
  .month label { grid-column: 1 / -1 }
  .week-control { width: 100% }
  .week-control strong { display: grid; line-height: 1.25 }
  .stats > div { padding: 12px }
  .stats strong { font: var(--md-sys-typescale-headline-medium-emphasized) }
  .stats .score { flex-direction: column; align-items: start; position: relative }
  .score .shape-badge { position: absolute; top: 0; right: 0; transform-origin: right top; transform: scale(.55) }
}
@container (width < 255px) {
  .stats .score { padding-top: 10px }
  .score .shape-badge { transform: scale(.42) }
}
</style>
