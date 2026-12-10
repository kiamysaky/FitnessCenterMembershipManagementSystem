<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { bookingsApi, coursesApi, schedulesApi } from '@/api/courses'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { bookingStatuses, courseDifficulties, type BookingStatus } from '@/types/enums'
import type { CourseBookingVO, CourseScheduleVO } from '@/types/responses'
import { addDays, isUpcoming, timeLabel, timestamp, today } from '@/utils/format'
import { choices, runAction } from '@/utils/forms'
import { useLocalPage, usePage, useQuery } from '@/utils/query'

const tab = ref('hall')
const day = ref('')
const category = ref<string>()
const bookingStatus = ref<BookingStatus>()
const { data: courses, loading: coursesLoading, failed: coursesFailed, reload: reloadCourses } = useQuery(() => coursesApi.list())
const { data: schedules, loading: schedulesLoading, failed: schedulesFailed, reload: reloadSchedules } = useQuery(() => schedulesApi.list())
const { data: bookings, loading: bookingsLoading, failed: bookingsFailed, page: bookingPage, pageSize: bookingSize, reload: reloadBookings, search } =
  usePage(paging => bookingsApi.list({ ...paging, status: bookingStatus.value || undefined }))
const categories = computed(() => [...new Set((courses.value ?? []).filter(row => row.status === 'ACTIVE').map(row => row.category))])
const byCourse = computed(() => new Map(courses.value?.map(row => [row.id, row])))
const bySchedule = computed(() => new Map(schedules.value?.map(row => [row.id, row])))
const upcoming = (row: CourseScheduleVO) => row.status === 'SCHEDULED' && isUpcoming(row.scheduleDate, row.startTime)
const rows = computed(() => (schedules.value ?? []).filter(row => {
  const course = byCourse.value.get(row.courseId)
  return upcoming(row) && (!day.value ? row.scheduleDate <= addDays(today(), 13) : row.scheduleDate === day.value)
    && (!category.value || course?.category === category.value)
}))
const { page, pageSize, visible } = useLocalPage(rows, 9)
watch([day, category], () => { page.value = 1 })

const bookingColumns: Column<CourseBookingVO>[] = [
  { key: 'scheduleId', label: '团课', width: 145, format: row => bySchedule.value.get(row.scheduleId)?.courseName ?? '场次 ' + row.scheduleId },
  { key: 'bookedAt', label: '预约时间', width: 146, format: row => timestamp(row.bookedAt) },
  { key: 'status', label: '状态', tags: bookingStatuses }, { key: 'checkedInAt', label: '签到时间', width: 144, format: row => timestamp(row.checkedInAt) },
  { key: 'cancelReason', label: '取消原因' },
]
function canCancel(row: CourseBookingVO) {
  const schedule = bySchedule.value.get(row.scheduleId)
  return schedule && upcoming(schedule) && (row.status === 'BOOKED' || row.status === 'WAITLISTED')
}
function book(row: CourseScheduleVO, wait: boolean) {
  void runAction(async () => {
    const booking = await bookingsApi.book({ scheduleId: row.id, allowWaitlist: wait })
    ElMessage.success(booking.status === 'WAITLISTED' ? '已加入候补，补位后将收到站内消息' : '团课预约成功')
    await Promise.all([reloadSchedules(), reloadBookings()])
  }, { confirm: wait ? '「' + row.courseName + '」当前已满，确认加入候补？' : undefined })
}
function cancel(row: CourseBookingVO) {
  void runAction(async () => {
    await bookingsApi.cancel(row.id)
    await Promise.all([reloadSchedules(), reloadBookings()])
  }, { confirm: '确认取消团课预约或退出候补？', success: '预约已取消' })
}
function refresh() { void Promise.all([reloadCourses(), reloadSchedules(), reloadBookings()]) }
</script>
<template>
  <PageHeading title="团课选课" description="浏览即将开课的团课，预约或加入候补。">
    <template #actions><el-button :loading="schedulesLoading" @click="refresh">刷新</el-button></template>
  </PageHeading>
  <section class="section-card">
    <el-tabs v-model="tab">
      <el-tab-pane label="选课大厅" name="hall">
        <div class="toolbar">
          <label for="course-day">上课日期</label>
          <input id="course-day" v-model="day" class="native-date" type="date" :min="today()" />
          <el-select v-model="category" placeholder="全部分类" aria-label="课程分类" clearable>
            <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
          </el-select>
          <el-button v-if="day" @click="day = ''">查看近两周</el-button><span v-else class="muted">未来两周</span>
        </div>
        <div v-loading="schedulesLoading || coursesLoading">
          <el-alert v-if="schedulesFailed || coursesFailed" title="团课信息加载失败" type="error" show-icon :closable="false" />
          <el-empty v-else-if="!rows.length" description="该时段暂无可预约团课" :image-size="70" />
          <div class="card-grid">
            <article v-for="row in visible" :key="row.id" class="member-card">
              <div class="split"><h2>{{ row.courseName }}</h2><el-tag :type="row.bookedCount < row.maxCapacity ? 'success' : 'warning'" size="small">{{ row.bookedCount < row.maxCapacity ? '余 ' + (row.maxCapacity - row.bookedCount) + ' 位' : '已满员' }}</el-tag></div>
              <p>{{ row.scheduleDate }} · {{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }}</p>
              <p class="muted">{{ row.coachName ?? '—' }} · {{ row.roomName }}</p>
              <p v-if="byCourse.get(row.courseId)" class="muted">{{ byCourse.get(row.courseId)?.category }} · {{ courseDifficulties[byCourse.get(row.courseId)!.difficulty] }}</p>
              <div class="stack-gap">
                <el-button v-if="row.bookedCount < row.maxCapacity" type="primary" @click="book(row, false)">预约课程</el-button>
                <el-button v-else type="primary" plain @click="book(row, true)">加入候补</el-button>
              </div>
            </article>
          </div>
        </div>
        <PagePager v-model="page" :page-size="pageSize" :total="rows.length" />
      </el-tab-pane>
      <el-tab-pane label="我的团课预约" name="bookings">
        <div class="toolbar">
          <el-select v-model="bookingStatus" placeholder="全部预约状态" aria-label="预约状态" clearable @change="search">
            <el-option v-for="item in choices(bookingStatuses)" :key="item.value" v-bind="item" />
          </el-select>
        </div>
        <DataTable :rows="bookings?.records ?? []" :columns="bookingColumns" :loading="bookingsLoading" :failed="bookingsFailed" :action-width="106">
          <template #actions="{ row }"><el-button v-if="canCancel(row)" text type="danger" @click="cancel(row)">取消预约</el-button></template>
        </DataTable>
        <PagePager v-model="bookingPage" :page-size="bookingSize" :total="bookings?.total ?? 0" />
      </el-tab-pane>
    </el-tabs>
  </section>
</template>
