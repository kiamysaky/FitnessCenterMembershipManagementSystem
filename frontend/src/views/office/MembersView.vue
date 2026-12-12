<script setup lang="ts">
import { ref, watch } from 'vue'
import { Download, Medal, Plus, Search } from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import { statusOptions } from './filters'
import { membersApi } from '@/api/members'
import BodyMetricsPanel from '@/components/BodyMetricsPanel.vue'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { genders, memberStatuses, type MemberStatus } from '@/types/enums'
import type { CreateMemberRequest, MemberStatusRequest, UpdateMemberRequest } from '@/types/requests'
import type { MemberVO } from '@/types/responses'
import { choices, openForm, phoneRule, registerFields, runAction, type Fields } from '@/utils/forms'
import { today } from '@/utils/format'
import { usePage } from '@/utils/query'

const keyword = ref('')
const status = ref<MemberStatus | ''>('')
const statuses = statusOptions(memberStatuses)
const levels = {
  普通会员: { shape: 'Circle', variant: 'surface' },
  银卡会员: { shape: 'Gem', variant: 'tonal' },
  金卡会员: { shape: 'Sunny', variant: 'warning' },
  黑金会员: { shape: 'Cookie12Sided', variant: 'primary' },
} as const
const medal = (name: string) => levels[name as keyof typeof levels] ?? levels.普通会员
const filters = () => ({ keyword: keyword.value.trim() || undefined, status: status.value || undefined })
const { data, failed, loading, page, pageSize, reload, search } = usePage(paging => membersApi.list({ ...filters(), ...paging }))
watch(status, search)
const metricOpen = ref(false)
const member = ref<MemberVO>()
const columns: Column<MemberVO>[] = [
  { key: 'memberNo', label: '会员编号', width: 129 }, { key: 'realName', label: '姓名', width: 90 },
  { key: 'phone', label: '手机号', width: 120 }, { key: 'gender', label: '性别', width: 76, format: row => genders[row.gender] },
  { key: 'levelName', label: '等级', width: 128, custom: true }, { key: 'points', label: '积分', width: 76 }, { key: 'status', label: '状态', width: 90, tags: memberStatuses },
]
const details: Fields<Pick<UpdateMemberRequest, 'gender' | 'birthDate' | 'emergencyContact' | 'healthNote'>> = [
  { name: 'gender', label: '性别', type: 'select', options: choices(genders) },
  { name: 'birthDate', label: '出生日期', type: 'date', latest: today() },
  { name: 'emergencyContact', label: '紧急联系人', maxLength: 100, span: true },
  { name: 'healthNote', label: '健康备注', type: 'textarea', maxLength: 500 },
]
function create() {
  openForm<CreateMemberRequest>({
    title: '会员建档', initial: { gender: 'UNKNOWN' }, fields: [...registerFields, ...details],
    async submit(body) { await membersApi.create(body); await search() },
  })
}
function edit(row: MemberVO) {
  openForm<UpdateMemberRequest>({
    title: '编辑会员档案', initial: {
      realName: row.realName, phone: row.phone, gender: row.gender, birthDate: row.birthDate ?? undefined,
      emergencyContact: row.emergencyContact ?? '', healthNote: row.healthNote ?? '', points: row.points,
    },
    fields: [
      { name: 'realName', label: '姓名', required: true, maxLength: 50 },
      { name: 'phone', label: '手机号', required: true, ...phoneRule, maxLength: 11 },
      ...details,
      { name: 'points', label: '积分', type: 'number', min: 0, precision: 0 },
    ],
    async submit(body) { await membersApi.update(row.id, body); await reload() },
  })
}
function changeStatus(row: MemberVO) {
  const allowed: MemberStatus[] = row.status === 'ACTIVE' ? ['FROZEN', 'LOST', 'CANCELLED'] : ['ACTIVE', 'CANCELLED']
  openForm<MemberStatusRequest>({
    title: '变更会员状态', initial: {},
    fields: [{ name: 'status', label: '新状态', type: 'select', required: true, options: allowed.map(value => ({ value, label: memberStatuses[value] })) }],
    confirm: ({ status }) => '确认将 ' + row.realName + ' 的状态改为「' + memberStatuses[status] + '」？' + (status === 'CANCELLED' ? '注销后无法恢复。' : ''),
    async submit(body) { await membersApi.status(row.id, body); await reload() },
  })
}
function metrics(row: MemberVO) { member.value = row; metricOpen.value = true }
</script>

<template>
  <PageHeading title="会员档案" eyebrow="Members" description="管理会员资料、积分与体测记录。">
    <template #actions>
      <el-button :icon="Download" @click="runAction(() => membersApi.exportCsv(filters()))">导出会员 CSV</el-button>
      <el-button type="primary" :icon="Plus" @click="create">新建会员</el-button>
    </template>
  </PageHeading>
  <section class="office-panel section-card">
    <form class="toolbar split" @submit.prevent="search">
      <M3ConnectedGroup v-model="status" aria-label="会员状态" :options="statuses" />
      <div class="toolbar office-search">
        <el-input v-model="keyword" aria-label="搜索会员" placeholder="姓名 / 会员编号 / 手机号" maxlength="50" clearable @clear="search" />
        <el-button native-type="submit" :icon="Search" :loading="loading">查询</el-button>
      </div>
    </form>
    <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" :action-width="202">
      <template #custom="{ row }">
        <div class="office-label">
          <M3ShapeBadge v-bind="medal(row.levelName)" :size="34" aria-hidden="true"><Medal /></M3ShapeBadge>
          {{ row.levelName }}
        </div>
      </template>
      <template #actions="{ row }">
        <el-button text type="primary" @click="edit(row)">编辑</el-button>
        <el-button v-if="row.status !== 'CANCELLED'" text type="primary" @click="changeStatus(row)">变更状态</el-button>
        <el-button text type="primary" @click="metrics(row)">体测</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
  <el-drawer v-model="metricOpen" class="office-drawer" :title="member ? member.realName + ' · 体测档案' : '体测档案'"
    size="min(850px, 96vw)" destroy-on-close>
    <BodyMetricsPanel v-if="member" :key="member.id" :member-id="member.id" editable>
      <template #summary="{ latest }">
        <div class="metric-summary">
          <div class="office-label">
            <M3ShapeBadge shape="Cookie12Sided" :size="84" variant="primary">{{ latest.bmi }}</M3ShapeBadge>
            <div><strong>最新 BMI</strong><time class="office-meta">{{ latest.recordDate }}</time></div>
          </div>
          <div><span class="office-meta">身高</span><strong>{{ latest.heightCm }} cm</strong></div>
          <div><span class="office-meta">体重</span><strong>{{ latest.weightKg }} kg</strong></div>
          <div v-if="latest.bodyFatRate != null"><span class="office-meta">体脂率</span><strong>{{ latest.bodyFatRate }}%</strong></div>
        </div>
      </template>
    </BodyMetricsPanel>
  </el-drawer>
</template>

<style scoped>
.metric-summary {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px 32px;
  background: var(--md-sys-color-surface-container-low);
  border-radius: 28px;
  padding: 12px 18px;
  font: var(--md-sys-typescale-title-medium-emphasized);
  font-variant-numeric: tabular-nums;
}
</style>
