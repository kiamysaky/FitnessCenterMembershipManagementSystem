<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { coachesApi } from '@/api/coaching'
import { coursesApi, schedulesApi } from '@/api/courses'
import BookingRoster from '@/components/BookingRoster.vue'
import DataTable, { type Column } from '@/components/DataTable.vue'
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
const { data, loading, failed, reload } = useQuery(() => schedulesApi.list({
  startDate: week.value, endDate: end.value, coachId: auth.isOffice ? undefined : auth.user?.coachId ?? undefined,
}), auth.isOffice || auth.user?.coachId != null)
watch(week, reload)
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
const selected = ref<CourseScheduleVO>()
const rosterOpen = ref(false)
const currentSchedule = computed(() => rows.value.find(row => row.id === selected.value?.id) ?? selected.value)
const columns: Column<CourseScheduleVO>[] = [
  { key: 'courseName', label: '团课' }, { key: 'coachName', label: '教练' }, { key: 'roomName', label: '教室' },
  { key: 'scheduleDate', label: '上课日期' },
  { key: 'startTime', label: '时段', width: 124, format: row => timeLabel(row.startTime) + '–' + timeLabel(row.endTime) },
  { key: 'bookedCount', label: '预约 / 容量', format: row => row.bookedCount + ' / ' + row.maxCapacity },
  { key: 'checkedInCount', label: '已签到', width: 80 }, { key: 'noShowCount', label: '缺席', width: 75 },
  { key: 'attendanceRate', label: '出勤率', format: row => row.attendanceRate + '%' }, { key: 'status', label: '状态', tags: scheduleStatuses },
]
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
  <PageHeading :title="auth.isOffice ? '团课排课' : '我的团课'" description="按周查看场次、预约候补名单与签到出勤情况。">
    <template #actions><el-button v-if="auth.isOffice" type="primary" @click="edit()">新建排课</el-button></template>
  </PageHeading>
  <section class="section-card">
    <el-alert v-if="!auth.isOffice && auth.user?.coachId == null" title="当前账号未绑定教练档案" type="warning" :closable="false" show-icon />
    <div class="toolbar split">
      <div class="week-control">
        <el-button @click="week = addDays(week, -7)">上一周</el-button>
        <input class="native-date" type="date" aria-label="选择排课周" :value="week" @change="setWeek" />
        <span class="muted">至 {{ end }}</span>
        <el-button @click="week = addDays(week, 7)">下一周</el-button>
        <el-button @click="week = monday()">本周</el-button>
      </div>
      <el-button v-if="auth.isOffice || auth.user?.coachId != null" :loading="loading" @click="reload">刷新</el-button>
    </div>
    <DataTable :rows="visible" :columns="columns" :loading="loading" :failed="failed" :action-width="auth.isOffice ? 181 : 111">
      <template #actions="{ row }">
        <el-button text type="primary" @click="roster(row)">预约名单</el-button>
        <template v-if="auth.isOffice && row.status !== 'CANCELLED'">
          <el-button text type="primary" @click="edit(row)">编辑</el-button>
          <el-button text type="danger" @click="cancelSchedule(row)">取消</el-button>
        </template>
      </template>
    </DataTable>
    <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
  </section>
  <el-drawer v-model="rosterOpen" :title="currentSchedule ? currentSchedule.courseName + ' · 预约与候补' : '预约与候补'"
    size="min(865px, 96vw)" destroy-on-close>
    <BookingRoster v-if="currentSchedule" :key="currentSchedule.id" :schedule="currentSchedule" @changed="reload" />
  </el-drawer>
</template>
