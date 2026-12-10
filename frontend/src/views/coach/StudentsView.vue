<script setup lang="ts">
import { reactive, ref } from 'vue'
import { membersApi } from '@/api/members'
import BodyMetricsPanel from '@/components/BodyMetricsPanel.vue'
import DataTable, { type Column } from '@/components/DataTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { memberStatuses } from '@/types/enums'
import type { MemberSearchRequest } from '@/types/requests'
import type { MemberVO } from '@/types/responses'
import { usePage } from '@/utils/query'

const auth = useAuthStore()
const linked = auth.user?.coachId != null
const filter = reactive<MemberSearchRequest>({})
const { data, loading, failed, page, pageSize, search } = usePage(paging => membersApi.list({ ...paging, keyword: filter.keyword?.trim() || undefined }), 10, linked)
const selected = ref<MemberVO>()
const open = ref(false)
const columns: Column<MemberVO>[] = [
  { key: 'memberNo', label: '会员编号', width: 129 }, { key: 'realName', label: '学员' },
  { key: 'levelName', label: '会员等级' }, { key: 'status', label: '状态', tags: memberStatuses },
]
function showMetrics(row: MemberVO) { selected.value = row; open.value = true }
</script>
<template>
  <PageHeading title="我的学员" description="查看名下学员的体测趋势并录入新记录。" />
  <section class="section-card">
    <el-alert v-if="!linked" type="warning" title="当前账号未绑定教练档案" show-icon :closable="false" />
    <form v-else class="toolbar" @submit.prevent="search">
      <el-input v-model="filter.keyword" placeholder="姓名 / 会员编号 / 手机号" aria-label="搜索学员" maxlength="50" clearable />
      <el-button native-type="submit" :loading="loading">查询</el-button>
    </form>
    <DataTable :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" empty-text="暂无学员">
      <template #actions="{ row }"><el-button text type="primary" @click="showMetrics(row)">查看与录入体测</el-button></template>
    </DataTable>
    <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
  </section>
  <el-drawer v-model="open" :title="selected?.realName + ' · 体测档案'" size="min(850px, 96vw)" destroy-on-close>
    <BodyMetricsPanel v-if="selected" :key="selected.id" :member-id="selected.id" editable />
  </el-drawer>
</template>
