<script setup lang="ts">
import { computed, ref } from 'vue'
import { coachesApi } from '@/api/coaching'
import { systemApi } from '@/api/system'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { coachStatuses, type CoachStatus } from '@/types/enums'
import type { CoachRequest, RegisterRequest } from '@/types/requests'
import type { AccountVO, CoachVO } from '@/types/responses'
import { money } from '@/utils/format'
import { choices, openForm, registerFields, runAction, type Fields } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'

type CoachForm = Omit<CoachRequest, 'account'> & Partial<RegisterRequest> & { mode?: 'new' | 'existing' }
const auth = useAuthStore()
const status = ref<CoachStatus>()
const { data, loading, failed, reload } = useQuery(() => coachesApi.list(status.value || undefined))
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
const columns: Column<CoachVO>[] = [
  { key: 'coachNo', label: '工号' }, { key: 'realName', label: '姓名' }, { key: 'specialty', label: '专长', width: 155 },
  { key: 'certification', label: '资质证书', width: 145 }, { key: 'hourlyRate', label: '课时费', format: row => money(row.hourlyRate) },
  { key: 'avgRating', label: '平均评分', format: row => row.avgRating > 0 ? row.avgRating + ' 星' : '暂无评分' },
  { key: 'status', label: '状态', tags: coachStatuses }, { key: 'bio', label: '简介', width: 145 },
]
const details: Fields<CoachForm> = [
  { name: 'coachNo', label: '教练工号', maxLength: 40, placeholder: '留空自动分配' },
  { name: 'specialty', label: '专长', required: true, maxLength: 200 },
  { name: 'certification', label: '资质证书', maxLength: 200 },
  { name: 'hourlyRate', label: '课时费（元）', type: 'number', min: 0, precision: 2 },
  { name: 'status', label: '状态', type: 'select', options: choices(coachStatuses), required: true },
  { name: 'bio', label: '简介', type: 'textarea', maxLength: 1000 },
]
function edit(row?: CoachVO) {
  void runAction(async () => {
    const available: AccountVO[] = []
    if (!row) {
      const known = new Set((await coachesApi.list()).map(coach => coach.userId))
      for (let pageNum = 1; ; pageNum++) {
        const list = await systemApi.accounts({ role: 'COACH', pageNum, pageSize: 100 })
        available.push(...list.records.filter(account => !known.has(account.id)))
        if (pageNum * list.pageSize >= list.total) break
      }
    }
    openForm<CoachForm>({
      title: row ? '编辑教练档案' : '新建教练档案',
      initial: row ? {
        coachNo: row.coachNo, specialty: row.specialty, certification: row.certification ?? '',
        hourlyRate: row.hourlyRate, bio: row.bio ?? '', status: row.status,
      } : { mode: 'new', status: 'ACTIVE', hourlyRate: 0 },
      fields(body) {
        if (row) return details
        if (!available.length) return [...registerFields, ...details]
        return [
          { name: 'mode', label: '教练账号', type: 'select', options: [{ value: 'new', label: '创建新账号' }, { value: 'existing', label: '绑定已有账号' }], required: true, span: true },
          ...(body.mode === 'existing'
            ? [{ name: 'userId', label: '未绑定的教练账号', type: 'select', options: available.map(item => ({ value: item.id, label: item.realName + ' · ' + item.username })), required: true, span: true } as const]
            : registerFields),
          ...details,
        ]
      },
      confirm: body => row?.status === 'ACTIVE' && body.status === 'INACTIVE' ? '确认停用教练 ' + (row.realName ?? row.coachNo) + '？' : '',
      async submit({ mode, username, realName, password, phone, userId, ...profile }) {
        if (row) await coachesApi.update(row.id, profile)
        else if (mode === 'existing') await coachesApi.create({ ...profile, userId })
        else await coachesApi.create({ ...profile, account: { username: username!, realName: realName!, password: password!, phone: phone! } })
        await reload()
      },
    })
  })
}
</script>
<template>
  <PageHeading title="教练档案" description="查看教练专长、资质、课时费与评价。">
    <template #actions><el-button v-if="auth.isAdmin" type="primary" @click="edit()">新建教练</el-button></template>
  </PageHeading>
  <section class="section-card">
    <div class="toolbar">
      <el-select v-model="status" placeholder="全部状态" aria-label="教练状态" clearable @change="reload">
        <el-option v-for="item in choices(coachStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <el-button :loading="loading" @click="reload">刷新</el-button>
    </div>
    <DataTable :rows="visible" :columns="columns" :loading="loading" :failed="failed">
      <template v-if="auth.isAdmin" #actions="{ row }"><el-button text type="primary" @click="edit(row)">编辑</el-button></template>
    </DataTable>
    <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
  </section>
</template>
