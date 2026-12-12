<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { Calendar, Clock, Refresh } from '@element-plus/icons-vue'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3PolygonButton from '@/components/m3/M3PolygonButton.vue'
import M3WavyProgress from '@/components/m3/M3WavyProgress.vue'
import { ElMessage } from 'element-plus'
import { bookingsApi, coursesApi, schedulesApi } from '@/api/courses'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { bookingStatuses, courseDifficulties, type BookingStatus } from '@/types/enums'
import type { CourseBookingVO, CourseScheduleVO } from '@/types/responses'
import { addDays, isUpcoming, timeLabel, timestamp, today } from '@/utils/format'
import { choices, runAction } from '@/utils/forms'
import { useLocalPage, usePage, useQuery } from '@/utils/query'

const tabs = [{ value: 'hall', label: '全部排课' }, { value: 'bookings', label: '我的预约' }]
const full = (row: CourseScheduleVO) => row.bookedCount >= row.maxCapacity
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

const reservations = computed(() => bookings.value?.records.map(row => ({ row, schedule: bySchedule.value.get(row.scheduleId) })) ?? [])
function canCancel(row: CourseBookingVO) {
  const schedule = bySchedule.value.get(row.scheduleId)
  return schedule && upcoming(schedule) && (row.status === 'BOOKED' || row.status === 'WAITLISTED')
}
function book(row: CourseScheduleVO, wait: boolean) {
  void runAction(async () => {
    const booking = await bookingsApi.book({ scheduleId: row.id, allowWaitlist: wait })
    ElMessage.success(booking.status === 'WAITLISTED' ? '已加入候补，补位后将收到站内消息' : '团课预约成功')
    bookingStatus.value = undefined
    await Promise.all([reloadSchedules(), search()])
    tab.value = 'bookings'
  }, { confirm: wait ? '「' + row.courseName + '」当前已满，确认加入候补？' : undefined })
}
function cancel(row: CourseBookingVO) {
  void runAction(async () => {
    await bookingsApi.cancel(row.id)
    await Promise.all([reloadSchedules(), reloadBookings()])
  }, { confirm: '确认取消团课预约或退出候补？', success: '预约已取消' })
}
function refresh() { void Promise.all([reloadCourses(), reloadSchedules(), reloadBookings()]) }

// 只在大厅可见时更新名额，保留当前筛选与分页。
let timer: number
onMounted(() => {
  timer = window.setInterval(() => {
    if (tab.value === 'hall' && !document.hidden && !schedulesLoading.value) void reloadSchedules()
  }, 30000)
})
onUnmounted(() => window.clearInterval(timer))
</script>

<template>
  <PageHeading title="团课选课" eyebrow="Group classes" description="满员的课程可加入候补，有人取消后按预约顺序递补。">
    <template #actions><el-button :icon="Refresh" :loading="schedulesLoading || coursesLoading || bookingsLoading" @click="refresh">刷新</el-button></template>
  </PageHeading>
  <section class="section-card office-panel">
    <div class="toolbar split">
      <M3ConnectedGroup v-model="tab" aria-label="团课视图" :options="tabs" />
      <div v-if="tab === 'hall'" class="page-actions">
        <label for="course-day">上课日期</label>
        <input id="course-day" v-model="day" class="native-date" type="date" :min="today()" />
        <el-select v-model="category" class="compact" placeholder="全部分类" aria-label="课程分类" clearable>
          <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button v-if="day" @click="day = ''">查看近两周</el-button><span v-else class="muted">未来两周</span>
      </div>
      <el-select v-else v-model="bookingStatus" placeholder="全部预约状态" aria-label="预约状态" clearable @change="search">
        <el-option v-for="item in choices(bookingStatuses)" :key="item.value" v-bind="item" />
      </el-select>
    </div>
    <template v-if="tab === 'hall'">
      <OfficeRecords :loading="(schedulesLoading && !schedules) || coursesLoading" :failed="schedulesFailed || coursesFailed"
        :empty="!rows.length" empty-text="该时段暂无可预约团课" @retry="refresh">
        <div class="office-grid">
          <article v-for="row in visible" :key="row.id" class="office-tile" :class="{ full: full(row) }">
            <header>
              <span class="eyebrow">{{ row.scheduleDate }} · {{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }}</span>
              <h2>{{ row.courseName }}</h2>
              <p>{{ row.coachName ?? '待定教练' }} · {{ row.roomName }}</p>
            </header>
            <div v-if="byCourse.get(row.courseId)" class="office-chips">
              <span>{{ byCourse.get(row.courseId)?.category }}</span>
              <span>{{ courseDifficulties[byCourse.get(row.courseId)!.difficulty] }}</span>
            </div>
            <div class="capacity">
              <div class="split">
                <strong>{{ full(row) ? '已满员' : '余 ' + (row.maxCapacity - row.bookedCount) + ' 位' }}</strong>
                <span>已约 {{ row.bookedCount }} / {{ row.maxCapacity }} 人</span>
              </div>
              <M3WavyProgress :value="row.bookedCount" :max="row.maxCapacity" :aria-label="row.courseName + ' 已预约名额占比'" />
            </div>
            <footer>
              <label class="split">
                <span><strong>{{ full(row) ? '加入候补' : '预约课程' }}</strong><small v-if="full(row)">补位成功后将收到站内消息</small></span>
                <M3PolygonButton :variant="full(row) ? 'tertiary' : 'primary'" :idle-shape="full(row) ? 'Cookie9Sided' : 'Squircle'"
                  :aria-label="(full(row) ? '加入候补 ' : '预约课程 ') + row.courseName" :title="full(row) ? '加入候补' : '预约课程'"
                  size="lg" @click="book(row, full(row))">
                  <Clock v-if="full(row)" /><Calendar v-else />
                </M3PolygonButton>
              </label>
            </footer>
          </article>
        </div>
      </OfficeRecords>
      <PagePager v-model="page" :page-size="pageSize" :total="rows.length" />
    </template>
    <template v-else>
      <OfficeRecords :loading="bookingsLoading" :failed="bookingsFailed" :empty="!reservations.length" empty-text="暂无预约记录" @retry="reloadBookings">
        <article v-for="{ row, schedule } in reservations" :key="row.id" class="record-item split">
          <div>
            <div class="page-actions">
              <h2>{{ schedule?.courseName ?? '场次 ' + row.scheduleId }}</h2>
              <el-tag :type="row.status === 'WAITLISTED' ? 'warning' : row.status === 'CHECKED_IN' ? 'success' : 'info'">
                {{ bookingStatuses[row.status] }}
              </el-tag>
            </div>
            <p v-if="schedule">{{ schedule.scheduleDate }} · {{ timeLabel(schedule.startTime) }}–{{ timeLabel(schedule.endTime) }} · {{ schedule.roomName }}</p>
            <time>预约于 {{ timestamp(row.bookedAt) }}<template v-if="row.checkedInAt"> · 签到于 {{ timestamp(row.checkedInAt) }}</template></time>
            <p v-if="row.cancelReason">取消原因 · {{ row.cancelReason }}</p>
          </div>
          <el-button v-if="canCancel(row)" plain type="danger" @click="cancel(row)">{{ row.status === 'WAITLISTED' ? '退出候补' : '取消预约' }}</el-button>
        </article>
      </OfficeRecords>
      <PagePager v-model="bookingPage" :page-size="bookingSize" :total="bookings?.total ?? 0" />
    </template>
  </section>
</template>

<style scoped>
.toolbar .page-actions { justify-content: flex-end }
.record-item h2 { font: var(--md-sys-typescale-title-medium-emphasized) }
header h2 { margin-block: 6px }
.capacity { margin-top: auto; background: var(--panel); border-radius: 20px; padding: 12px 16px }
.full .capacity { background: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.wavy { margin-top: 8px }
.full .wavy { --md-sys-color-primary: var(--md-sys-color-tertiary) }
.office-tile footer { margin-top: 0; padding-top: 8px }
footer label { cursor: pointer; gap: 4px }
footer label > span { flex: 1; min-width: 0 }
footer strong { font: var(--md-sys-typescale-title-medium-emphasized) }
@container (width < 620px) {
  .toolbar .page-actions { justify-content: flex-start }
}
</style>
