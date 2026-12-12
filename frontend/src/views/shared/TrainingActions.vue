<script setup lang="ts">
import { computed } from 'vue'
import { trainingsApi } from '@/api/coaching'
import { useAuthStore } from '@/stores/auth'
import type { TrainingCompleteRequest, TrainingRateRequest } from '@/types/requests'
import type { PrivateTrainingVO } from '@/types/responses'
import { isUpcoming, timeLabel } from '@/utils/format'
import { openForm, runAction } from '@/utils/forms'

const props = defineProps<{ row: PrivateTrainingVO; reload: () => Promise<void> }>()
const auth = useAuthStore()
const isMember = computed(() => auth.role === 'MEMBER')
const canManage = computed(() => auth.isAdmin || (auth.role === 'COACH' && auth.user?.coachId === props.row.coachId))
const upcoming = (row: PrivateTrainingVO) => isUpcoming(row.trainingDate, row.startTime)
function confirm(row: PrivateTrainingVO) {
  void runAction(async () => { await trainingsApi.confirm(row.id); await props.reload() }, { success: '私教预约已确认' })
}
function complete(row: PrivateTrainingVO) {
  openForm<TrainingCompleteRequest>({
    title: '完成私教核销', initial: {}, submitLabel: '确认核销',
    fields: [{ name: 'coachRemark', label: '课后训练备注', type: 'textarea', required: true, maxLength: 1000 }],
    confirm: '确认已完成本次私教训练？核销将扣减课包 1 次。',
    async submit(body) { await trainingsApi.complete(row.id, body); await props.reload() },
  })
}
function cancel(row: PrivateTrainingVO) {
  void runAction(async () => { await trainingsApi.cancel(row.id); await props.reload() }, {
    confirm: '确认取消 ' + row.trainingDate + ' ' + timeLabel(row.startTime) + ' 的私教预约？', success: '预约已取消',
  })
}
function rate(row: PrivateTrainingVO) {
  openForm<TrainingRateRequest>({
    title: '评价私教课程', initial: { rating: 0 }, submitLabel: '提交评价',
    fields: [
      { name: 'rating', label: '星级评分', type: 'rating', required: true, min: 1, max: 5, span: true },
      { name: 'reviewComment', label: '评价内容', type: 'textarea', maxLength: 500 },
    ],
    async submit(body) { await trainingsApi.rate(row.id, body); await props.reload() },
    success: '评价已提交',
  })
}
</script>

<template>
  <el-button v-if="canManage && row.status === 'PENDING' && upcoming(row)" type="primary" @click="confirm(row)">确认预约</el-button>
  <el-button v-if="canManage && row.status === 'CONFIRMED'" type="primary" @click="complete(row)">完成核销</el-button>
  <el-button v-if="(canManage || isMember) && ['PENDING', 'CONFIRMED'].includes(row.status) && upcoming(row)"
    type="danger" text @click="cancel(row)">取消预约</el-button>
  <el-button v-if="isMember && row.status === 'COMPLETED' && row.rating == null" type="primary" @click="rate(row)">评价课程</el-button>
</template>
