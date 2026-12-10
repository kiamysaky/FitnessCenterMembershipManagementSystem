<script setup lang="ts">
import { reactive, ref } from 'vue'
import { systemApi } from '@/api/system'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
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
  void runAction(async () => { await systemApi.backup(); await reloadAudits() }, { success: '已开始下载 SQL 备份' })
}
</script>
<template>
  <PageHeading title="系统治理" description="维护账号状态、追溯关键操作、导出数据库备份。" />
  <section class="section-card">
    <el-tabs v-model="tab">
      <el-tab-pane label="账号管理" name="accounts">
        <form class="toolbar" @submit.prevent="searchAccounts">
          <el-input v-model="accountFilter.keyword" placeholder="姓名 / 用户名 / 手机号" aria-label="搜索账号" clearable />
          <el-select v-model="accountFilter.role" placeholder="全部角色" aria-label="账号角色" clearable>
            <el-option v-for="item in choices(roles)" :key="item.value" v-bind="item" />
          </el-select>
          <el-select v-model="accountFilter.status" placeholder="全部状态" aria-label="账号状态" clearable>
            <el-option v-for="item in choices(accountStatuses)" :key="item.value" v-bind="item" />
          </el-select>
          <el-button native-type="submit" :loading="accountsLoading">查询</el-button>
        </form>
        <DataTable :rows="accounts?.records ?? []" :columns="accountColumns" :loading="accountsLoading" :failed="accountsFailed" :action-width="105">
          <template #actions="{ row }">
            <el-tag v-if="row.id === auth.user?.id" type="info">当前账号</el-tag>
            <el-button v-else text :type="row.status === 'ACTIVE' ? 'danger' : 'primary'" @click="toggle(row)">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
          </template>
        </DataTable>
        <PagePager v-model="accountPage" :page-size="accountSize" :total="accounts?.total ?? 0" />
      </el-tab-pane>
      <el-tab-pane label="审计日志" name="audit">
        <form class="toolbar" @submit.prevent="searchAudits">
          <el-input v-model="auditFilter.module" placeholder="模块，如 MEMBER_CARD" aria-label="审计模块" clearable />
          <el-input v-model="auditFilter.action" placeholder="操作，如 FREEZE_CARD" aria-label="审计操作" clearable />
          <input v-model="auditFilter.startDate" class="native-date" type="date" aria-label="审计起始日期" :max="auditFilter.endDate" />
          <input v-model="auditFilter.endDate" class="native-date" type="date" aria-label="审计截止日期" :min="auditFilter.startDate" />
          <el-button native-type="submit" :loading="auditsLoading">查询</el-button>
        </form>
        <DataTable :rows="audits?.records ?? []" :columns="auditColumns" :loading="auditsLoading" :failed="auditsFailed" />
        <PagePager v-model="auditPage" :page-size="auditSize" :total="audits?.total ?? 0" />
      </el-tab-pane>
      <el-tab-pane label="数据库备份" name="backup">
        <h2 class="section-title">SQLite 数据库备份</h2>
        <p class="section-note">导出标准 .sql 文件，包含建表语句与业务数据。课程设计演示时可直接下载此文件，在独立的 SQLite 数据库中导入核验。</p>
        <el-button type="primary" @click="backup">下载 .sql 备份</el-button>
      </el-tab-pane>
    </el-tabs>
  </section>
</template>
