<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { coachesApi } from '@/api/coaching'
import { announcementsApi } from '@/api/community'
import AnnouncementList from '@/components/AnnouncementList.vue'
import KpiGrid from '@/components/KpiGrid.vue'
import PageHeading from '@/components/PageHeading.vue'
import { useAuthStore } from '@/stores/auth'
import { scheduleStatuses, trainingStatuses } from '@/types/enums'
import { addDays, monday, timeLabel, today } from '@/utils/format'
import { useQuery } from '@/utils/query'

const auth = useAuthStore()
const linked = auth.user?.coachId != null
const week = ref(monday())
const month = ref(today().slice(0, 7))
const { data, failed, loading, reload } = useQuery(() => coachesApi.summary({
  weekStart: week.value, month: month.value || today().slice(0, 7),
}), linked)
watch([week, month], () => { if (linked) void reload() })
const { data: announcements, loading: noticesLoading, failed: noticesFailed } = useQuery(() => announcementsApi.list({ status: 'PUBLISHED', pageSize: 3 }))
const kpi = computed(() => [
  { label: '本月完成团课', value: data.value?.completedGroupLessons ?? '—' },
  { label: '本月完成私教', value: data.value?.completedPrivateLessons ?? '—' },
  { label: '本月服务学员人次', value: data.value?.studentVisits ?? '—' },
  { label: '本月平均评分', value: data.value?.monthlyAvgRating == null ? '—' : data.value.monthlyAvgRating + ' 星' },
])
</script>
<template>
  <PageHeading title="教练工作台" description="查看月度授课业绩和个人周排班。" />
  <el-alert v-if="!linked" type="warning" title="当前账号未绑定教练档案" show-icon :closable="false" />
  <el-alert v-else-if="failed" type="error" title="工作台数据加载失败" show-icon :closable="false" />
  <template v-if="linked">
    <div class="toolbar"><label for="performance-month">业绩月份</label><input id="performance-month" v-model="month" class="native-date" type="month" /><el-button :loading="loading" @click="reload">刷新</el-button></div>
    <div v-loading="loading"><KpiGrid :items="kpi" /></div>
    <section class="section-card" v-loading="loading">
      <div class="toolbar split">
        <h2 class="section-title">本周排班</h2>
        <div class="week-control">
          <el-button @click="week = addDays(week, -7)">上一周</el-button>
          <span>{{ week }} 至 {{ addDays(week, 6) }}</span>
          <el-button @click="week = addDays(week, 7)">下一周</el-button>
        </div>
      </div>
      <div class="two-columns">
        <div>
          <div class="split"><strong>团课场次</strong><RouterLink to="/coach/schedules">查看名单</RouterLink></div>
          <el-empty v-if="!data?.courseSchedules.length" :image-size="57" description="本周暂无团课" />
          <article v-for="row in data?.courseSchedules" :key="row.id" class="record-item">
            <div class="split"><strong>{{ row.courseName }}</strong><el-tag size="small">{{ scheduleStatuses[row.status] }}</el-tag></div>
            <p>{{ row.scheduleDate }} · {{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }} · {{ row.roomName }}</p>
          </article>
        </div>
        <div>
          <div class="split"><strong>私教预约</strong><RouterLink to="/coach/private-trainings">管理私教</RouterLink></div>
          <el-empty v-if="!data?.privateTrainings.length" :image-size="57" description="本周暂无私教" />
          <article v-for="row in data?.privateTrainings" :key="row.id" class="record-item">
            <div class="split"><strong>{{ data?.students.find(student => student.id === row.memberId)?.realName ?? '会员 ' + row.memberId }}</strong><el-tag size="small">{{ trainingStatuses[row.status] }}</el-tag></div>
            <p>{{ row.trainingDate }} · {{ timeLabel(row.startTime) }}–{{ timeLabel(row.endTime) }}</p>
          </article>
        </div>
      </div>
    </section>
  </template>
  <section class="section-card">
    <div class="split"><h2 class="section-title">场馆公告</h2><RouterLink to="/coach/notices">全部公告</RouterLink></div>
    <AnnouncementList :rows="announcements?.records ?? []" :loading="noticesLoading" :failed="noticesFailed" />
  </section>
</template>
