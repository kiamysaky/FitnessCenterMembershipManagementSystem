<script setup lang="ts">
import { reactive, ref } from 'vue'
import { DataLine, Search } from '@element-plus/icons-vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import MetricSummary from '@/views/shared/MetricSummary.vue'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
import { views } from '@/views/office/filters'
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
const view = ref('grid')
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
  <PageHeading title="我的学员" eyebrow="My students" description="打开学员档案，查看体测变化或录入新数据。" />
  <section class="section-card office-panel">
    <el-alert v-if="!linked" type="warning" title="当前账号未绑定教练档案" show-icon :closable="false" />
    <template v-else>
      <div class="toolbar split">
        <form class="toolbar office-search" @submit.prevent="search">
          <el-input v-model="filter.keyword" placeholder="姓名 / 会员编号 / 手机号" aria-label="搜索学员" maxlength="50" clearable @clear="search" />
          <el-button type="primary" :icon="Search" native-type="submit" :loading="loading">查询</el-button>
        </form>
        <M3ConnectedGroup v-model="view" :options="views" aria-label="学员视图" />
      </div>
      <OfficeRecords v-if="view === 'grid'" :loading="loading" :failed="failed" :empty="!data?.records.length" empty-text="暂无学员" @retry="search">
        <div class="office-grid">
          <article v-for="row in data?.records" :key="row.id" class="office-tile">
            <header class="split">
              <div class="office-label">
                <M3ShapeBadge :shape="row.status === 'ACTIVE' ? 'Cookie7Sided' : 'Slanted'" :size="60"
                  :variant="row.status === 'ACTIVE' ? 'tonal' : 'warning'" aria-hidden="true">{{ row.realName.slice(0, 1) }}</M3ShapeBadge>
                <div><h2>{{ row.realName }}</h2><small>{{ row.memberNo }}</small></div>
              </div>
              <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'warning'">{{ memberStatuses[row.status] }}</el-tag>
            </header>
            <footer class="split">
              <span class="muted">{{ row.levelName }}</span>
              <el-button :icon="DataLine" type="primary" @click="showMetrics(row)">查看与录入体测</el-button>
            </footer>
          </article>
        </div>
      </OfficeRecords>
      <DataTable v-else :rows="data?.records ?? []" :columns="columns" :loading="loading" :failed="failed" empty-text="暂无学员">
        <template #actions="{ row }"><el-button text type="primary" @click="showMetrics(row)">查看与录入体测</el-button></template>
      </DataTable>
      <PagePager v-model="page" :page-size="pageSize" :total="data?.total ?? 0" />
    </template>
  </section>
  <el-drawer v-model="open" class="office-drawer" :title="selected?.realName + ' · 体测档案'" size="min(850px, 96vw)" destroy-on-close>
    <BodyMetricsPanel v-if="selected" :key="selected.id" :member-id="selected.id" editable>
      <template #summary="{ latest }"><MetricSummary :latest="latest" /></template>
    </BodyMetricsPanel>
  </el-drawer>
</template>
