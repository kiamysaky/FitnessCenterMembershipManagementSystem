<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { checkinsApi } from '@/api/operations'
import { membersApi } from '@/api/members'
import DataTable, { type Column } from '@/components/DataTable.vue'
import KpiGrid from '@/components/KpiGrid.vue'
import MemberPicker from '@/components/MemberPicker.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { checkinStatuses } from '@/types/enums'
import type { CheckinFilter, CheckinRequest } from '@/types/requests'
import type { CheckinVO } from '@/types/responses'
import { timestamp } from '@/utils/format'
import { choices, idRule, openForm, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const auth = useAuthStore()
const filter = reactive<CheckinFilter>({})
const keyword = ref('')
const memberLabels = reactive(new Map<number, string>())
const tab = ref(auth.isOffice ? 'active' : 'history')
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => checkinsApi.list({
  ...paging, memberId: filter.memberId, status: tab.value === 'active' ? 'IN_GYM' : filter.status || undefined,
  startDate: tab.value === 'history' ? filter.startDate || undefined : undefined,
  endDate: tab.value === 'history' ? filter.endDate || undefined : undefined,
}))
const columns = computed<Column<CheckinVO>[]>(() => [
  ...(auth.isOffice ? [{ key: 'memberId', label: '会员', width: 150,
    format: (row: CheckinVO) => memberLabels.get(row.memberId) ?? '会员 ID ' + row.memberId } as const] : []),
  { key: 'cardId', label: '会员卡 ID', width: 100 },
  { key: 'checkInTime', label: '入场时间', width: 147, format: row => timestamp(row.checkInTime) },
  { key: 'checkOutTime', label: '签退时间', width: 147, format: row => timestamp(row.checkOutTime) },
  { key: 'durationMinutes', label: '在场时长（分钟）', width: 135 },
  { key: 'status', label: '状态', tags: checkinStatuses }, { key: 'remark', label: '备注' },
])
if (auth.isOffice) watch(data, (result) => {
  const ids = new Set(result?.records.map(row => row.memberId))
  for (const id of ids) {
    if (memberLabels.has(id)) continue
    memberLabels.set(id, '会员 ID ' + id)
    void membersApi.get(id).then(member => memberLabels.set(id, member.realName + ' · ' + member.memberNo))
      .catch(() => memberLabels.delete(id))
  }
})
let interval: number
onMounted(() => { if (auth.isOffice) interval = window.setInterval(() => {
  if (!document.hidden && !loading.value) void reload()
}, 30000) })
onUnmounted(() => window.clearInterval(interval))

function reportEntry(row: CheckinVO) {
  ElMessage.success(row.remainingTimes == null ? '入场签到成功' : '入场签到成功，次卡剩余 ' + row.remainingTimes + ' 次')
}
function quickEnter() {
  const value = keyword.value.trim()
  if (!value) { ElMessage.warning('请输入会员编号或手机号'); return }
  void runAction(async () => {
    reportEntry(await checkinsApi.enter({ keyword: value }))
    keyword.value = ''
    await reload()
  })
}
function enter() {
  openForm<CheckinRequest>({
    title: '选择会员入场', initial: {},
    fields: [
      { name: 'memberId', label: '会员', type: 'member', activeOnly: true, required: true, span: true },
      { name: 'cardId', label: '指定会员卡 ID', ...idRule, placeholder: '留空自动选卡', span: true },
      { name: 'remark', label: '备注', type: 'textarea', maxLength: 500 },
    ],
    async submit(body) { await checkinsApi.enter(body); await reload() },
    success: '入场签到成功',
  })
}
function exit(row: CheckinVO) {
  void runAction(async () => { await checkinsApi.exit(row.id); await reload() }, { success: '会员已签退' })
}
</script>
<template>
  <PageHeading :title="auth.isOffice ? '入场签到' : '我的签到'"
    :description="auth.isOffice ? '办理前台入场和签退，查看实时在场情况。' : '查询入场、签退时间与在场时长。'">
    <template #actions><el-button v-if="auth.isOffice" type="primary" @click="enter">选择会员入场</el-button></template>
  </PageHeading>
  <KpiGrid v-if="auth.isOffice" :items="[{ label: '实时在场人数', value: data?.activeInGymCount ?? '—' }]" />
  <section v-if="auth.isOffice" class="section-card">
    <h2 class="section-title">快速签到</h2>
    <form class="toolbar" @submit.prevent="quickEnter">
      <el-input v-model="keyword" maxlength="50" placeholder="输入会员编号或手机号" aria-label="会员编号或手机号" clearable />
      <el-button type="primary" native-type="submit">签到入场</el-button>
    </form>
  </section>
  <section class="section-card">
    <el-tabs v-if="auth.isOffice" v-model="tab" @tab-change="search">
      <el-tab-pane label="实时在场" name="active" /><el-tab-pane label="签到记录" name="history" />
    </el-tabs>
    <form class="toolbar" @submit.prevent="search">
      <MemberPicker v-if="auth.isOffice" v-model="filter.memberId" />
      <template v-if="tab === 'history'">
        <el-select v-model="filter.status" placeholder="全部签到状态" aria-label="签到状态" clearable>
          <el-option v-for="item in choices(checkinStatuses)" :key="item.value" v-bind="item" />
        </el-select>
        <input v-model="filter.startDate" class="native-date" type="date" aria-label="起始日期" :max="filter.endDate" />
        <input v-model="filter.endDate" class="native-date" type="date" aria-label="截止日期" :min="filter.startDate" />
      </template>
      <el-button native-type="submit" :loading="loading">查询</el-button>
    </form>
    <DataTable :rows="data?.records ?? []" :columns="columns" :failed="failed" :loading="loading" :empty-text="tab === 'active' ? '当前暂无在场会员' : '暂无签到记录'">
      <template v-if="auth.isOffice" #actions="{ row }">
        <el-button v-if="row.status === 'IN_GYM'" type="primary" text @click="exit(row)">签退</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
</template>
