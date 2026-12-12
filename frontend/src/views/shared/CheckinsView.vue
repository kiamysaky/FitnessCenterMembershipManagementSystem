<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { checkinsApi } from '@/api/operations'
import { membersApi } from '@/api/members'
import DataTable, { type Column } from '@/components/DataTable.vue'
import { Plus, Refresh, Right, Search } from '@element-plus/icons-vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3PolygonButton from '@/components/m3/M3PolygonButton.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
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
const tabs = [{ value: 'active', label: '实时在场' }, { value: 'history', label: '签到记录' }]
const tab = ref(auth.isOffice ? 'active' : 'history')
const { data, loading, failed, page, pageSize, reload, search } = usePage(paging => checkinsApi.list({
  ...paging, memberId: filter.memberId, status: tab.value === 'active' ? 'IN_GYM' : filter.status || undefined,
  startDate: tab.value === 'history' ? filter.startDate || undefined : undefined,
  endDate: tab.value === 'history' ? filter.endDate || undefined : undefined,
}))
watch(tab, () => {
  // 切换列表时清除旧行，定时刷新时保留在场卡片，避免页面跳动。
  data.value = undefined
  void search()
})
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
  <header v-if="auth.isOffice" class="office-hero gate">
    <div class="office-label">
      <M3ShapeBadge shape="Cookie9Sided" variant="primary" :size="124" aria-label="实时在场人数">
        <strong :class="{ many: (data?.activeInGymCount ?? 0) > 99 }">{{ failed ? '—' : data?.activeInGymCount ?? '—' }}</strong>
      </M3ShapeBadge>
      <div>
        <span class="eyebrow">实时在场人数</span>
        <h1>快速签到</h1>
        <p>每 30 秒自动刷新</p>
      </div>
    </div>
    <form @submit.prevent="quickEnter">
      <div class="entry">
        <el-input v-model="keyword" maxlength="50" placeholder="会员编号或手机号" aria-label="会员编号或手机号" clearable />
        <M3PolygonButton size="lg" variant="primary" aria-label="签到入场" title="签到入场" @click="quickEnter"><Right /></M3PolygonButton>
      </div>
      <div class="split">
        <span>按回车键签到入场</span>
        <el-button :icon="Plus" @click="enter">选择会员入场</el-button>
      </div>
    </form>
  </header>
  <PageHeading v-else title="我的签到" eyebrow="Visit history" description="按日期和签到状态查询每次入场、签退时间与在场时长。" />
  <section class="section-card office-panel">
    <div v-if="auth.isOffice" class="toolbar split">
      <M3ConnectedGroup v-model="tab" :options="tabs" aria-label="签到视图" />
      <el-button :icon="Refresh" :loading="loading" @click="reload">刷新</el-button>
    </div>
    <form class="toolbar" @submit.prevent="search">
      <MemberPicker v-if="auth.isOffice" v-model="filter.memberId" />
      <template v-if="tab === 'history'">
        <el-select v-model="filter.status" placeholder="全部签到状态" aria-label="签到状态" clearable>
          <el-option v-for="item in choices(checkinStatuses)" :key="item.value" v-bind="item" />
        </el-select>
        <input v-model="filter.startDate" class="native-date" type="date" aria-label="起始日期" :max="filter.endDate" />
        <input v-model="filter.endDate" class="native-date" type="date" aria-label="截止日期" :min="filter.startDate" />
      </template>
      <el-button :icon="Search" type="primary" native-type="submit" :loading="loading">查询</el-button>
    </form>
    <OfficeRecords v-if="auth.isOffice && tab === 'active'" :loading="loading && !data" :failed="failed" :empty="!data?.records.length"
      empty-text="当前暂无在场会员" @retry="reload">
      <div class="office-grid" :inert="loading">
        <article v-for="row in data?.records" :key="row.id" class="office-tile">
          <header class="split">
            <h2>{{ memberLabels.get(row.memberId) ?? '会员 ID ' + row.memberId }}</h2>
            <el-tag type="success">在场</el-tag>
          </header>
          <div>
            <span class="office-meta">入场时间</span>
            <strong>{{ timestamp(row.checkInTime) }}</strong>
            <p v-if="row.durationMinutes != null">已在场 {{ row.durationMinutes }} 分钟</p>
            <p v-if="row.remark">{{ row.remark }}</p>
          </div>
          <footer class="split">
            <small>会员卡 ID {{ row.cardId }}</small>
            <el-button v-if="row.status === 'IN_GYM'" type="primary" :icon="Right" @click="exit(row)">签退</el-button>
          </footer>
        </article>
      </div>
    </OfficeRecords>
    <DataTable v-else :rows="data?.records ?? []" :columns="columns" :failed="failed" :loading="loading" empty-text="暂无签到记录">
      <template v-if="auth.isOffice" #actions="{ row }">
        <el-button v-if="row.status === 'IN_GYM'" type="primary" text @click="exit(row)">签退</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
</template>

<style scoped>
.gate form { flex: 1 1 340px; min-width: 0; max-width: 540px }
.gate .office-label { flex-wrap: wrap }
.gate strong { font: var(--md-sys-typescale-display-medium-emphasized); letter-spacing: -.04em }
.gate .many { font: var(--md-sys-typescale-headline-medium-emphasized) }
.entry { display: flex; align-items: center; gap: 4px; margin-bottom: 8px }
.entry .el-input { min-width: 0; --control-height: 54px; font: var(--md-sys-typescale-title-medium) }
.entry :deep(.el-input__wrapper) { border-radius: 20px; background: var(--panel) }
.gate .el-button { background: var(--panel); color: var(--ink) }
.office-tile h2 { font: var(--md-sys-typescale-title-medium-emphasized) }
.office-tile strong { font: var(--md-sys-typescale-title-large-emphasized) }
</style>
