<script setup lang="ts">
import { ref } from 'vue'
import M3WavyProgress from './m3/M3WavyProgress.vue'
import { ElMessage } from 'element-plus'
import { bookingsApi } from '@/api/courses'
import { useAuthStore } from '@/stores/auth'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PagePager from '@/components/PagePager.vue'
import { bookingStatuses, type BookingStatus } from '@/types/enums'
import type { BookCourseRequest } from '@/types/requests'
import type { CourseBookingVO, CourseScheduleVO } from '@/types/responses'
import { isUpcoming, timestamp } from '@/utils/format'
import { choices, openForm, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const props = defineProps<{ schedule: CourseScheduleVO }>()
const emit = defineEmits<{ changed: [] }>()
const auth = useAuthStore()
const status = ref<BookingStatus>()
// 接口按 ID 倒序分页，递补则按预约时间和 ID 正序。仅在出现候补时取齐本场候补名单。
async function waitlist() {
  const rows: CourseBookingVO[] = []
  for (let pageNum = 1; ; pageNum++) {
    const result = await bookingsApi.list({ scheduleId: props.schedule.id, status: 'WAITLISTED', pageNum, pageSize: 100 })
    rows.push(...result.records)
    if (!result.records.length || rows.length >= result.total) break
  }
  return rows.sort((a, b) => a.bookedAt === b.bookedAt ? a.id - b.id : a.bookedAt < b.bookedAt ? -1 : 1)
}
const { data, loading, failed, page, pageSize, reload, search } = usePage(async paging => {
  const waitingOnly = status.value === 'WAITLISTED'
  const result = waitingOnly ? undefined : await bookingsApi.list({
    ...paging, scheduleId: props.schedule.id, status: status.value || undefined,
  })
  // 单独获取顺位失败时，已加载的预约仍可核销。
  const waiting = !result ? await waitlist() : result.records.some(row => row.status === 'WAITLISTED')
    ? await waitlist().catch(() => []) : []
  const positions = new Map(waiting.map((row, index) => [row.id, index + 1]))
  const start = (paging.pageNum - 1) * paging.pageSize
  return {
    ...paging, positions, total: result?.total ?? waiting.length,
    records: result?.records ?? waiting.slice(start, start + paging.pageSize),
  }
})
const columns: Column<CourseBookingVO>[] = [
  { key: 'memberId', label: '会员 ID', width: 80 },
  { key: 'status', label: '预约状态', custom: true, width: 136 },
  { key: 'bookedAt', label: '预约时间', width: 145, format: row => timestamp(row.bookedAt) },
  { key: 'checkedInAt', label: '核销时间', width: 145, format: row => timestamp(row.checkedInAt) },
  { key: 'cancelReason', label: '取消原因' },
]
const upcoming = () => props.schedule.status === 'SCHEDULED' && isUpcoming(props.schedule.scheduleDate, props.schedule.startTime)
function addBooking() {
  openForm<BookCourseRequest>({
    title: '代会员预约', initial: { scheduleId: props.schedule.id, allowWaitlist: true },
    fields: [
      { name: 'memberId', label: '会员', type: 'member', activeOnly: true, required: true, span: true },
      { name: 'allowWaitlist', label: '满员时接受候补', type: 'switch' },
    ],
    async submit(body) {
      const booking = await bookingsApi.book(body)
      ElMessage.info(bookingStatuses[booking.status])
      await reload()
      emit('changed')
    },
  })
}
function finish(row: CourseBookingVO, result: 'CHECKED_IN' | 'NO_SHOW') {
  void runAction(async () => {
    await bookingsApi.checkin(row.id, { status: result })
    await reload()
    emit('changed')
  }, { confirm: result === 'NO_SHOW' ? '确认将该会员标为缺席？' : undefined, success: result === 'CHECKED_IN' ? '已签到核销' : '已标记缺席' })
}
function cancel(row: CourseBookingVO) {
  void runAction(async () => {
    await bookingsApi.cancel(row.id)
    await reload()
    emit('changed')
  }, { confirm: '确认取消该会员的团课预约？', success: '预约已取消' })
}
</script>
<template>
  <section class="capacity" :class="{ full: schedule.bookedCount >= schedule.maxCapacity }">
    <div class="split"><strong>{{ schedule.roomName }}</strong><span>{{ schedule.bookedCount >= schedule.maxCapacity ? '已满员' : '已预约' }} {{ schedule.bookedCount }} / {{ schedule.maxCapacity }} 人</span></div>
    <M3WavyProgress :value="schedule.bookedCount" :max="schedule.maxCapacity" aria-label="团课预约进度" />
  </section>
  <div class="toolbar">
    <el-select v-model="status" placeholder="全部预约状态" aria-label="预约状态" clearable @change="search">
      <el-option v-for="item in choices(bookingStatuses)" :key="item.value" v-bind="item" />
    </el-select>
    <el-button :loading="loading" @click="reload">刷新名单</el-button>
    <el-button v-if="auth.isOffice && upcoming()" type="primary" @click="addBooking">代会员预约</el-button>
  </div>
  <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" :action-width="187">
    <template #custom="{ row }">
      <el-tag v-if="row.status === 'WAITLISTED'" type="warning">
        {{ data?.positions.has(row.id) ? '候补第 ' + data.positions.get(row.id) + ' 位' : '候补中' }}
      </el-tag>
      <el-tag v-else-if="row.status === 'CHECKED_IN'" type="success">已签到核销</el-tag>
      <el-tag v-else :type="row.status === 'BOOKED' ? 'primary' : row.status === 'NO_SHOW' ? 'danger' : 'info'">
        {{ bookingStatuses[row.status] }}
      </el-tag>
    </template>
    <template #actions="{ row }">
      <template v-if="row.status === 'BOOKED' && schedule.status !== 'CANCELLED'">
        <el-button text type="primary" @click="finish(row, 'CHECKED_IN')">签到核销</el-button>
        <el-button text type="warning" @click="finish(row, 'NO_SHOW')">缺席</el-button>
      </template>
      <el-button v-if="auth.isOffice && upcoming() && ['BOOKED', 'WAITLISTED'].includes(row.status)" text type="danger" @click="cancel(row)">取消</el-button>
    </template>
  </DataTable>
  <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
</template>
<style scoped>
.capacity { padding: 16px; margin-bottom: 16px; background: var(--panel); border-radius: 24px; font: var(--md-sys-typescale-body-medium) }
.capacity.full { background: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.full .wavy { --md-sys-color-primary: var(--md-sys-color-tertiary) }
.capacity .split { margin-bottom: 8px; overflow-wrap: anywhere }
</style>
