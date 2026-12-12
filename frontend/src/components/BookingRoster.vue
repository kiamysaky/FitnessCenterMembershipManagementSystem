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
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => bookingsApi.list({
  ...paging, scheduleId: props.schedule.id, status: status.value || undefined,
}))
const columns: Column<CourseBookingVO>[] = [
  { key: 'memberId', label: '会员 ID', width: 80 },
  { key: 'status', label: '预约状态', tags: bookingStatuses },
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
  <section class="capacity">
    <div class="split"><strong>{{ schedule.roomName }}</strong><span>已预约 {{ schedule.bookedCount }} / {{ schedule.maxCapacity }} 人</span></div>
    <M3WavyProgress :value="schedule.bookedCount" :max="schedule.maxCapacity" aria-label="团课预约进度" />
  </section>
  <div class="toolbar">
    <el-select v-model="status" placeholder="全部预约状态" aria-label="预约状态" clearable @change="search">
      <el-option v-for="item in choices(bookingStatuses)" :key="item.value" v-bind="item" />
    </el-select>
    <el-button v-if="auth.isOffice && upcoming()" type="primary" @click="addBooking">代会员预约</el-button>
  </div>
  <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" :action-width="187">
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
.capacity .split { margin-bottom: 8px }
</style>
