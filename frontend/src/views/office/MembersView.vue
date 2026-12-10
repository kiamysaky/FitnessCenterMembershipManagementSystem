<script setup lang="ts">
import { reactive, ref } from 'vue'
import { membersApi } from '@/api/members'
import BodyMetricsPanel from '@/components/BodyMetricsPanel.vue'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { genders, memberStatuses, type MemberStatus } from '@/types/enums'
import type { CreateMemberRequest, MemberSearchRequest, MemberStatusRequest, UpdateMemberRequest } from '@/types/requests'
import type { MemberVO } from '@/types/responses'
import { choices, openForm, phoneRule, registerFields, runAction, type Fields } from '@/utils/forms'
import { today } from '@/utils/format'
import { usePage } from '@/utils/query'

const filter = reactive<MemberSearchRequest>({})
const filters = () => ({ ...filter, keyword: filter.keyword?.trim() || undefined, status: filter.status || undefined })
const { data, failed, loading, page, pageSize, reload, search } = usePage(paging => membersApi.list({ ...filters(), ...paging }))
const metricOpen = ref(false)
const member = ref<MemberVO>()
const columns: Column<MemberVO>[] = [
  { key: 'memberNo', label: '会员编号', width: 129 }, { key: 'realName', label: '姓名' },
  { key: 'phone', label: '手机号', width: 120 }, { key: 'gender', label: '性别', format: row => genders[row.gender] },
  { key: 'levelName', label: '等级' }, { key: 'points', label: '积分' }, { key: 'status', label: '状态', tags: memberStatuses },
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
  <PageHeading title="会员档案" description="维护会员资料、状态和体测历史。">
    <template #actions>
      <el-button @click="runAction(() => membersApi.exportCsv(filters()))">导出会员 CSV</el-button>
      <el-button type="primary" @click="create">新建会员</el-button>
    </template>
  </PageHeading>
  <section class="section-card">
    <form class="toolbar" @submit.prevent="search">
      <el-input v-model="filter.keyword" aria-label="搜索会员" placeholder="姓名 / 会员编号 / 手机号" maxlength="50" clearable />
      <el-select v-model="filter.status" aria-label="会员状态" placeholder="全部状态" clearable>
        <el-option v-for="item in choices(memberStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <el-button native-type="submit" :loading="loading">查询</el-button>
    </form>
    <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" :action-width="202">
      <template #actions="{ row }">
        <el-button text type="primary" @click="edit(row)">编辑</el-button>
        <el-button v-if="row.status !== 'CANCELLED'" text type="primary" @click="changeStatus(row)">变更状态</el-button>
        <el-button text type="primary" @click="metrics(row)">体测</el-button>
      </template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
  <el-drawer v-model="metricOpen" :title="member ? member.realName + ' · 体测档案' : '体测档案'" size="min(850px, 96vw)" destroy-on-close>
    <BodyMetricsPanel v-if="member" :key="member.id" :member-id="member.id" editable />
  </el-drawer>
</template>
