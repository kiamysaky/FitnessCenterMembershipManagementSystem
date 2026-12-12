<script setup lang="ts">
import { Plus, Refresh } from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import OfficeRecords from './OfficeRecords.vue'
import CoachRating from './CoachRating.vue'
import { statusOptions, views } from './filters'
import { computed, ref, watch } from 'vue'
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
const view = ref('grid')
const status = ref<CoachStatus | ''>('')
const statuses = statusOptions(coachStatuses)
const specialties = (value: string) => value.split(/[,，、;；/｜|\n]+/).map(item => item.trim()).filter(Boolean)
const { data, loading, failed, reload } = useQuery(() => coachesApi.list(status.value || undefined))
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows)
watch(status, () => { page.value = 1; void reload() })
const columns: Column<CoachVO>[] = [
  { key: 'coachNo', label: '工号' }, { key: 'realName', label: '姓名' }, { key: 'specialty', label: '专长', width: 176, custom: true },
  { key: 'certification', label: '资质证书', width: 145 }, { key: 'hourlyRate', label: '参考课时费', width: 124, format: row => money(row.hourlyRate) },
  { key: 'avgRating', label: '平均评分', custom: true, width: 135 },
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
  <PageHeading title="教练档案" eyebrow="Coaching team" description="查看教练专长、资质、参考课时费与会员评分。">
    <template #actions><el-button v-if="auth.isAdmin" type="primary" :icon="Plus" @click="edit()">新建教练</el-button></template>
  </PageHeading>
  <section class="section-card office-panel">
    <div class="toolbar">
      <div class="page-actions">
        <M3ConnectedGroup v-model="status" aria-label="教练状态" :options="statuses" />
        <el-button :icon="Refresh" :loading="loading" @click="reload">刷新</el-button>
      </div>
      <M3ConnectedGroup v-model="view" aria-label="教练视图" :options="views" />
    </div>
    <OfficeRecords v-if="view === 'grid'" :loading="loading" :failed="failed" :empty="!rows.length" empty-text="暂无匹配教练" @retry="reload">
      <div class="office-grid">
        <article v-for="row in visible" :key="row.id" class="office-tile">
          <header class="split">
            <div><small>{{ row.coachNo }}</small><h2>{{ row.realName || '未填写姓名' }}</h2></div>
            <CoachRating :score="row.avgRating" />
          </header>
          <div class="office-chips">
            <span v-for="(item, index) in specialties(row.specialty)" :key="index">{{ item }}</span>
          </div>
          <div v-if="row.certification"><small>资质证书</small>{{ row.certification }}</div>
          <p v-if="row.bio">{{ row.bio }}</p>
          <footer class="split">
            <div><small>参考课时费</small><strong>{{ money(row.hourlyRate) }}</strong></div>
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ coachStatuses[row.status] }}</el-tag>
            <el-button v-if="auth.isAdmin" @click="edit(row)">编辑</el-button>
          </footer>
        </article>
      </div>
    </OfficeRecords>
    <DataTable v-else :rows="visible" :columns="columns" :loading="loading" :failed="failed" :action-width="85">
      <template #custom="{ row, column }">
        <CoachRating v-if="column.key === 'avgRating'" :score="row.avgRating" compact />
        <div v-else class="office-chips">
          <span v-for="(item, index) in specialties(row.specialty)" :key="index">{{ item }}</span>
        </div>
      </template>
      <template v-if="auth.isAdmin" #actions="{ row }"><el-button text type="primary" @click="edit(row)">编辑</el-button></template>
    </DataTable>
    <PagePager v-model="page" :total="rows.length" :page-size="pageSize" />
  </section>
</template>
<style scoped>
.office-tile small { margin-bottom: 4px }
.office-tile strong { font: var(--md-sys-typescale-title-large-emphasized); color: var(--md-sys-color-primary) }
.office-chips > span { white-space: normal }
</style>
