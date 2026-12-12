<script setup lang="ts">
import { reactive, ref } from 'vue'
import { systemApi } from '@/api/system'
import DataTable, { type Column } from '@/components/DataTable.vue'
import { Download, Finished, Search } from '@element-plus/icons-vue'
import M3PolygonButton from '@/components/m3/M3PolygonButton.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3LoadingIndicator from '@/components/m3/M3LoadingIndicator.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { accountStatuses, roles } from '@/types/enums'
import type { AccountFilter, AuditLogFilter } from '@/types/requests'
import type { AccountVO, AuditLogVO } from '@/types/responses'
import { timestamp } from '@/utils/format'
import { choices, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const auth = useAuthStore()
const tab = ref('accounts')
const tabs = [{ value: 'accounts', label: '账号启停管理' }, { value: 'audit', label: '关键操作审计日志' }]
const exportState = ref<'idle' | 'loading' | 'done' | 'failed'>('idle')
const feedback = {
  idle: '包含建表语句与业务数据，请妥善保管下载文件。',
  loading: '正在生成 SQL 备份…',
  done: '已开始下载 .sql 文件，本次导出已记入审计日志。',
  failed: '导出失败，请稍后重试。',
}
const accountFilter = reactive<AccountFilter>({})
const auditFilter = reactive<AuditLogFilter>({})
const { data: accounts, loading: accountsLoading, failed: accountsFailed, page: accountPage, pageSize: accountSize, reload: reloadAccounts, search: searchAccounts } =
  usePage(paging => systemApi.accounts({ ...paging, keyword: accountFilter.keyword?.trim() || undefined, role: accountFilter.role || undefined, status: accountFilter.status || undefined }))
const { data: audits, loading: auditsLoading, failed: auditsFailed, page: auditPage, pageSize: auditSize, reload: reloadAudits, search: searchAudits } =
  usePage(paging => systemApi.audits({
    ...paging, module: auditFilter.module?.trim() || undefined, action: auditFilter.action?.trim() || undefined,
    startDate: auditFilter.startDate || undefined, endDate: auditFilter.endDate || undefined,
  }))
const accountColumns: Column<AccountVO>[] = [
  { key: 'username', label: '账号' }, { key: 'realName', label: '姓名' }, { key: 'phone', label: '手机号', width: 122 },
  { key: 'role', label: '角色', format: row => roles[row.role] }, { key: 'status', label: '状态', tags: accountStatuses },
  { key: 'createdAt', label: '创建时间', width: 145, format: row => timestamp(row.createdAt) },
]
const auditColumns: Column<AuditLogVO>[] = [
  { key: 'operatorName', label: '操作人' }, { key: 'module', label: '模块', width: 136 },
  { key: 'action', label: '操作', width: 158 }, { key: 'detail', label: '记录详情', width: 205 },
  { key: 'createdAt', label: '操作时间', width: 145, format: row => timestamp(row.createdAt) },
]
function toggle(row: AccountVO) {
  const status = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  const verb = accountStatuses[status]
  void runAction(async () => { await systemApi.status(row.id, { status }); await Promise.all([reloadAccounts(), reloadAudits()]) }, {
    confirm: '确认' + verb + '账号 ' + row.username + '？', success: '账号已' + verb,
  })
}
function backup() {
  if (!auth.isAdmin || exportState.value === 'loading') return
  void runAction(async () => {
    exportState.value = 'loading'
    try {
      await systemApi.backup()
      exportState.value = 'done'
    } catch {
      exportState.value = 'failed'
      return
    }
    await reloadAudits()
  })
}
</script>
<template>
  <header class="office-hero">
    <div>
      <span class="eyebrow">系统治理 · SQLite</span>
      <h1>数据库备份</h1>
      <p role="status">{{ feedback[exportState] }}</p>
    </div>
    <div class="download">
      <M3PolygonButton idle-shape="Squircle" hover-shape="SoftBurst" active-shape="SoftBurst"
        :active="exportState === 'loading'" :disabled="exportState === 'loading'" variant="primary" size="lg"
        aria-label="下载 .sql 备份" title="下载 .sql 备份" @click="backup">
        <M3LoadingIndicator v-if="exportState === 'loading'" :size="28" contained />
        <Finished v-else-if="exportState === 'done'" />
        <Download v-else />
      </M3PolygonButton>
      <span>导出 .sql</span>
    </div>
  </header>
  <section class="section-card office-panel">
    <div class="toolbar"><M3ConnectedGroup v-model="tab" :options="tabs" aria-label="系统管理视图" /></div>
    <template v-if="tab === 'accounts'">
      <form class="toolbar" @submit.prevent="searchAccounts">
        <el-input v-model="accountFilter.keyword" placeholder="姓名 / 用户名 / 手机号" aria-label="搜索账号" clearable />
        <el-select v-model="accountFilter.role" placeholder="全部角色" aria-label="账号角色" clearable>
          <el-option v-for="item in choices(roles)" :key="item.value" v-bind="item" />
        </el-select>
        <el-select v-model="accountFilter.status" placeholder="全部状态" aria-label="账号状态" clearable>
          <el-option v-for="item in choices(accountStatuses)" :key="item.value" v-bind="item" />
        </el-select>
        <el-button :icon="Search" native-type="submit" :loading="accountsLoading">查询</el-button>
      </form>
      <DataTable :rows="accounts?.records ?? []" :columns="accountColumns" :loading="accountsLoading" :failed="accountsFailed" :action-width="105">
        <template #actions="{ row }">
          <el-tag v-if="row.id === auth.user?.id" type="info">当前账号</el-tag>
          <el-button v-else text :type="row.status === 'ACTIVE' ? 'danger' : 'primary'" @click="toggle(row)">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
        </template>
      </DataTable>
      <PagePager v-model="accountPage" :page-size="accountSize" :total="accounts?.total ?? 0" />
    </template>
    <template v-else>
      <form class="toolbar" @submit.prevent="searchAudits">
        <el-input v-model="auditFilter.module" placeholder="模块，如 MEMBER_CARD" aria-label="审计模块" clearable />
        <el-input v-model="auditFilter.action" placeholder="操作，如 FREEZE_CARD" aria-label="审计操作" clearable />
        <input v-model="auditFilter.startDate" class="native-date" type="date" aria-label="审计起始日期" :max="auditFilter.endDate" />
        <input v-model="auditFilter.endDate" class="native-date" type="date" aria-label="审计截止日期" :min="auditFilter.startDate" />
        <el-button :icon="Search" native-type="submit" :loading="auditsLoading">查询</el-button>
      </form>
      <DataTable :rows="audits?.records ?? []" :columns="auditColumns" :loading="auditsLoading" :failed="auditsFailed" />
      <PagePager v-model="auditPage" :page-size="auditSize" :total="audits?.total ?? 0" />
    </template>
  </section>
</template>

<style scoped>
.office-hero { background-color: var(--md-sys-color-tertiary-container); color: var(--md-sys-color-on-tertiary-container) }
.download { display: grid; place-items: center; gap: 6px; font: var(--md-sys-typescale-label-large-emphasized) }
.download .poly-button { --size: 84px }
.office-panel > .toolbar { margin-bottom: 24px }
</style>
