<script setup lang="ts">
import { computed } from 'vue'
import { cardsApi } from '@/api/cards'
import { announcementsApi } from '@/api/community'
import AnnouncementList from '@/components/AnnouncementList.vue'
import CardAlertTable from '@/components/CardAlertTable.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { cardStatuses, cardTypes } from '@/types/enums'
import { money } from '@/utils/format'
import { useLocalPage, useQuery } from '@/utils/query'

const { data, failed, loading, reload } = useQuery(() => cardsApi.list())
const { data: alerts, failed: alertsFailed, loading: alertsLoading, reload: reloadAlerts } = useQuery(() => cardsApi.alerts())
const { data: news, failed: newsFailed, loading: newsLoading, reload: reloadNews } = useQuery(() => announcementsApi.list({ status: 'PUBLISHED', pageSize: 4 }))
const rows = computed(() => data.value ?? [])
const { page, pageSize, visible } = useLocalPage(rows, 6)
function refresh() { void Promise.all([reload(), reloadAlerts(), reloadNews()]) }
</script>
<template>
  <PageHeading title="会员中心" description="查看会员卡、到期与余额提醒，以及最新场馆公告。">
    <template #actions><el-button :loading="loading" @click="refresh">刷新</el-button></template>
  </PageHeading>
  <section class="section-card" v-loading="loading">
    <h2 class="section-title">我的会员卡</h2>
    <el-alert v-if="failed" type="error" title="会员卡加载失败" show-icon :closable="false" />
    <el-empty v-else-if="!rows.length" :image-size="68" description="暂无会员卡，可联系前台办理" />
    <div class="card-grid">
      <article v-for="row in visible" :key="row.id" class="member-card">
        <div class="split"><h3>{{ cardTypes[row.cardType] }}</h3><el-tag :type="row.status === 'ACTIVE' ? 'success' : 'warning'" size="small">{{ cardStatuses[row.status] }}</el-tag></div>
        <p class="muted">{{ row.cardNo }}</p>
        <dl>
          <div><dt>开卡日期</dt><dd>{{ row.startDate }}</dd></div>
          <div><dt>到期日期</dt><dd>{{ row.endDate ?? '长期有效' }}</dd></div>
          <div v-if="row.cardType === 'TIMES' || row.cardType === 'PRIVATE_PACKAGE'"><dt>剩余次数</dt><dd>{{ row.remainingTimes }} 次</dd></div>
          <div v-if="row.cardType === 'STORED_VALUE'"><dt>储值余额</dt><dd>{{ money(row.balance) }}</dd></div>
        </dl>
      </article>
    </div>
    <PagePager v-model="page" :page-size="pageSize" :total="rows.length" />
  </section>
  <div class="two-columns stack-gap">
    <section class="section-card">
      <h2 class="section-title">会员卡预警</h2>
      <CardAlertTable :rows="alerts ?? []" :failed="alertsFailed" :loading="alertsLoading" />
    </section>
    <section class="section-card">
      <div class="split"><h2 class="section-title">场馆公告</h2><RouterLink to="/member/notices">全部公告</RouterLink></div>
      <AnnouncementList :rows="news?.records ?? []" :failed="newsFailed" :loading="newsLoading" />
    </section>
  </div>
</template>
