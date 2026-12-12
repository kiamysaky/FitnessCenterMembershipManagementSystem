<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { coachesApi } from '@/api/coaching'
import { coursesApi, schedulesApi } from '@/api/courses'
import BookingRoster from '@/components/BookingRoster.vue'
import { ArrowLeft, ArrowRight, Plus, Refresh } from '@element-plus/icons-vue'
import M3WavyProgress from '@/components/m3/M3WavyProgress.vue'
import M3PolygonButton from '@/components/m3/M3PolygonButton.vue'
import OfficeRecords from './OfficeRecords.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { scheduleStatuses } from '@/types/enums'
import type { ScheduleRequest } from '@/types/requests'
import type { CourseScheduleVO } from '@/types/responses'
import { addDays, monday, timeLabel, today } from '@/utils/format'
import { choices, openForm, runAction } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

const auth = useAuthStore()
const week = ref(monday())
const end = computed(() => addDays(week.value, 6))
const canView = computed(() => auth.isOffice || auth.user?.coachId != null)
const { data, loading, failed, reload } = useQuery(() => schedulesApi.list({
  startDate: week.value, endDate: end.value, coachId: auth.isOffice ? undefined : auth.user?.coachId ?? undefined,
}), canView.value)
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
const selected = ref<CourseScheduleVO>()
const rosterOpen = ref(false)
const currentSchedule = computed(() => rows.value.find(row => row.id === selected.value?.id) ?? selected.value)
watch(week, () => {
  page.value = 1
  if (canView.value) void reload()
})
const isFull = (row: CourseScheduleVO) => row.bookedCount >= row.maxCapacity
const weekday = new Intl.DateTimeFormat('zh-CN', { timeZone: 'Asia/Shanghai', weekday: 'short' })
function edit(row?: CourseScheduleVO) {
  void runAction(async () => {
    const [courses, coaches] = await Promise.all([coursesApi.list(), coachesApi.list()])
    openForm<ScheduleRequest>({
      title: row ? '调整排课' : '新建排课',
      initial: row ? {
        courseId: row.courseId, coachId: row.coachId, roomName: row.roomName, scheduleDate: row.scheduleDate,
        startTime: timeLabel(row.startTime), endTime: timeLabel(row.endTime), maxCapacity: row.maxCapacity, status: row.status,
      } : { scheduleDate: today() > week.value && today() <= end.value ? today() : week.value, status: 'SCHEDULED' },
      fields: [
        { name: 'courseId', label: '团课', type: 'select', required: true, options: courses.filter(item => item.status === 'ACTIVE' || item.id === row?.courseId).map(item => ({ value: item.id, label: item.courseName })) },
        { name: 'coachId', label: '教练', type: 'select', required: true, options: coaches.filter(item => item.status === 'ACTIVE' || item.id === row?.coachId).map(item => ({ value: item.id, label: item.realName ?? item.coachNo })) },
        { name: 'roomName', label: '教室', required: true, maxLength: 80 },
        { name: 'scheduleDate', label: '上课日期', type: 'date', required: true },
        { name: 'startTime', label: '开始时间', type: 'time', required: true },
        { name: 'endTime', label: '结束时间', type: 'time', required: true },
        { name: 'maxCapacity', label: '场次容量', type: 'number', min: 1, precision: 0, placeholder: '默认使用课程容量' },
        ...(row ? [{ name: 'status', label: '状态', type: 'select', options: choices(scheduleStatuses).filter(item => item.value !== 'CANCELLED') } as const] : []),
      ],
      validate(body) {
        if (body.startTime >= body.endTime) return '结束时间须晚于开始时间'
        if (row && body.maxCapacity != null && body.maxCapacity < row.bookedCount) return '场次容量不能少于已预约人数'
      },
      async submit(body) {
        if (row) await schedulesApi.update(row.id, body)
        else await schedulesApi.create(body)
        if (body.scheduleDate < week.value || body.scheduleDate > end.value) week.value = monday(body.scheduleDate)
        else await reload()
      },
    })
  })
}
function cancelSchedule(row: CourseScheduleVO) {
  void runAction(async () => { await schedulesApi.cancel(row.id); await reload() }, {
    confirm: '确认取消「' + row.courseName + '」？本场未核销的预约和候补也将取消。', success: '排课已取消',
  })
}
function roster(row: CourseScheduleVO) { selected.value = row; rosterOpen.value = true }
function setWeek(event: Event) {
  const value = (event.target as HTMLInputElement).value
  if (value) week.value = monday(value)
}
</script>
<template>
  <PageHeading :title="auth.isOffice ? '团课排课' : '我的团课'" eyebrow="Weekly schedule" description="按周查看场次、候补名单和出勤情况。">
    <template #actions><el-button v-if="auth.isOffice" :icon="Plus" type="primary" @click="edit()">新建排课</el-button></template>
  </PageHeading>
  <section class="section-card office-panel">
    <el-alert v-if="!canView" title="当前账号未绑定教练档案" type="warning" :closable="false" show-icon />
    <template v-else>
      <div class="toolbar split">
        <div class="week-control week-navigation">
          <M3PolygonButton aria-label="上一周" title="上一周" @click="week = addDays(week, -7)"><ArrowLeft /></M3PolygonButton>
          <div class="week-control">
            <input class="native-date" type="date" aria-label="选择排课周" :value="week" @change="setWeek" />
            <span class="muted">至 {{ end }}</span>
          </div>
          <M3PolygonButton aria-label="下一周" title="下一周" @click="week = addDays(week, 7)"><ArrowRight /></M3PolygonButton>
        </div>
        <div class="week-control">
          <el-button @click="week = monday()">本周</el-button>
          <el-button :icon="Refresh" :loading="loading" @click="reload">刷新</el-button>
        </div>
      </div>
      <OfficeRecords :loading="loading" :failed="failed" :empty="!rows.length" empty-text="本周暂无排课" @retry="reload">
        <article v-for="row in visible" :key="row.id" class="session">
          <div class="session-time" :class="{ today: row.scheduleDate === today() }">
            <time :datetime="row.scheduleDate">{{ row.scheduleDate }} · {{ weekday.format(new Date(row.scheduleDate)) }}</time>
            <strong>{{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }}</strong>
          </div>
          <div class="lesson">
            <h2>{{ row.courseName }}</h2>
            <span>{{ row.coachName || '未指定教练' }} · {{ row.roomName }}</span>
          </div>
          <div class="occupancy" :class="{ full: isFull(row) }">
            <div class="split">
              <strong>{{ isFull(row) ? '已满员' : '已预约' }}</strong>
              <span>{{ row.bookedCount }} / {{ row.maxCapacity }} 人</span>
            </div>
            <M3WavyProgress :aria-label="row.courseName + ' 上座率'" :value="row.bookedCount" :max="row.maxCapacity" />
          </div>
          <div class="attendance">
            <el-tag :type="row.status === 'CANCELLED' ? 'danger' : 'info'">{{ scheduleStatuses[row.status] }}</el-tag>
            <span>出勤率 {{ row.attendanceRate }}%</span>
            <small class="office-meta">已签到 {{ row.checkedInCount }} 人 · 缺席 {{ row.noShowCount }} 人</small>
          </div>
          <div class="page-actions">
            <el-button @click="roster(row)">预约名单</el-button>
            <template v-if="auth.isOffice && row.status !== 'CANCELLED'">
              <el-button text type="primary" @click="edit(row)">编辑</el-button>
              <el-button text type="danger" @click="cancelSchedule(row)">取消</el-button>
            </template>
          </div>
        </article>
      </OfficeRecords>
      <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
    </template>
  </section>
  <el-drawer v-model="rosterOpen" class="office-drawer" :title="currentSchedule ? currentSchedule.courseName + ' · 预约与候补' : '预约与候补'"
    size="min(890px, 96vw)" destroy-on-close>
    <BookingRoster v-if="currentSchedule" :key="currentSchedule.id" :schedule="currentSchedule" @changed="reload" />
  </el-drawer>
</template>

<style scoped>
.week-navigation { display: grid; grid-template-columns: auto minmax(0, 1fr) auto; max-width: 100% }
.week-navigation .week-control { justify-content: center; gap: 4px 10px; min-width: 0 }
.session {
  display: grid;
  grid-template-columns: 158px 1.2fr minmax(152px, 1fr) minmax(170px, 1fr) auto;
  gap: 18px;
  padding: 14px;
  border-radius: 28px;
  background-color: var(--md-sys-color-surface-container-low);
  align-items: center;
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}
.session + .session { margin-top: 10px }
.session-time { background: var(--md-sys-color-surface-container-high); padding: 14px; border-radius: 20px }
.session-time.today { background: var(--md-sys-color-primary-container); color: var(--md-sys-color-on-primary-container) }
.session-time time, .attendance { font: var(--md-sys-typescale-label-medium) }
.session-time strong { display: block; font: var(--md-sys-typescale-title-large-emphasized); letter-spacing: -.03em }
.lesson h2 { font: var(--md-sys-typescale-title-medium-emphasized); margin-bottom: 4px }
.lesson span { color: var(--muted) }
.occupancy { padding: 10px 12px; border-radius: 18px; background: var(--panel) }
.full { background: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.full .wavy { --md-sys-color-primary: var(--md-sys-color-tertiary) }
.wavy, .attendance small { margin-top: 6px }
.attendance .el-tag { margin-right: 6px }
.page-actions { gap: 2px }
.page-actions .is-text { padding-inline: 8px }
@container (width < 960px) {
  .session { grid-template-columns: 158px 1fr 1fr; gap: 12px }
  .page-actions { grid-column: span 2; justify-content: flex-end }
}
@container (width < 620px) {
  .session { grid-template-columns: repeat(2, minmax(0, 1fr)) }
  .session-time { padding: 10px }
  .session-time strong { font-size: 18px }
}
@container (width < 370px) {
  .session { grid-template-columns: minmax(0, 1fr) }
  .page-actions { grid-column: auto; justify-content: flex-start }
}
</style>
