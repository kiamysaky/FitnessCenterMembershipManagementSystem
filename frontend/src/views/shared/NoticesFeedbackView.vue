<script setup lang="ts">
import { ref } from 'vue'
import { ChatDotRound, Check, Clock, Lock, Plus } from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import OfficeRecords from '@/views/office/OfficeRecords.vue'
import { announcementsApi, feedbackApi } from '@/api/community'
import AnnouncementList from '@/components/AnnouncementList.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { announcementStatuses, feedbackStatuses, type AnnouncementStatus, type FeedbackStatus } from '@/types/enums'
import type { AnnouncementRequest, FeedbackReplyRequest, FeedbackRequest } from '@/types/requests'
import type { AnnouncementVO, FeedbackVO } from '@/types/responses'
import { timestamp } from '@/utils/format'
import { choices, openForm, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const auth = useAuthStore()
const isMember = auth.role === 'MEMBER'
const canSeeFeedback = auth.isOffice || isMember
const noticeStatus = ref<AnnouncementStatus>()
const feedbackStatus = ref<FeedbackStatus>()
const tabs = [{ value: 'notices', label: '场馆公告' }, { value: 'feedback', label: '意见反馈' }]
const states = {
  PENDING: { shape: 'Slanted', variant: 'warning', icon: Clock },
  REPLIED: { shape: 'Clover4Leaf', variant: 'tertiary', icon: Check },
  CLOSED: { shape: 'Squircle', variant: 'surface', icon: Lock },
} as const
const tab = ref('notices')
const { data: notices, loading: noticesLoading, failed: noticesFailed, page: noticePage, pageSize: noticeSize, reload: reloadNotices, search: searchNotices } =
  usePage(paging => announcementsApi.list({ ...paging, status: auth.isOffice ? noticeStatus.value || undefined : 'PUBLISHED' }), 8)
const { data: feedback, loading: feedbackLoading, failed: feedbackFailed, page: feedbackPage, pageSize: feedbackSize, reload: reloadFeedback, search: searchFeedback } =
  usePage(paging => feedbackApi.list({ ...paging, status: feedbackStatus.value || undefined }), 8, canSeeFeedback)

function edit(row?: AnnouncementVO) {
  openForm<AnnouncementRequest>({
    title: row ? '编辑公告' : '新建公告',
    initial: row ? { title: row.title, content: row.content, pinned: row.pinned, status: row.status } : { pinned: false, status: 'PUBLISHED' },
    fields: [
      { name: 'title', label: '公告标题', required: true, maxLength: 120, span: true },
      { name: 'content', label: '公告内容', type: 'textarea', required: true, maxLength: 5000 },
      { name: 'status', label: '发布状态', type: 'select', required: true, options: choices(announcementStatuses) },
      { name: 'pinned', label: '置顶公告', type: 'switch' },
    ],
    confirm: body => row?.status === 'PUBLISHED' && body.status === 'DRAFT' ? '确认下线此公告？公告会保留为草稿。' : '',
    async submit(body) {
      if (row) await announcementsApi.update(row.id, body)
      else await announcementsApi.create(body)
      await searchNotices()
    },
  })
}
function updateNotice(row: AnnouncementVO, change: Partial<AnnouncementRequest>, confirm?: string) {
  void runAction(async () => {
    await announcementsApi.update(row.id, { title: row.title, content: row.content, status: row.status, pinned: row.pinned, ...change })
    await reloadNotices()
  }, { confirm, success: '公告已更新' })
}
function remove(row: AnnouncementVO) {
  void runAction(async () => { await announcementsApi.remove(row.id); await reloadNotices() }, {
    confirm: '确认删除「' + row.title + '」？', success: '公告已删除',
  })
}
function submitFeedback() {
  openForm<FeedbackRequest>({
    title: '提交意见反馈', initial: {},
    fields: [
      { name: 'category', label: '分类', type: 'select', required: true, options: ['场馆服务', '课程体验', '会员卡务', '设备与环境', '其他'].map(value => ({ value, label: value })) },
      { name: 'title', label: '标题', required: true, maxLength: 120, span: true },
      { name: 'content', label: '反馈内容', type: 'textarea', required: true, maxLength: 3000 },
    ],
    async submit(body) { await feedbackApi.create(body); feedbackStatus.value = undefined; await searchFeedback(); tab.value = 'feedback' },
    success: '意见反馈已提交',
  })
}
function reply(row: FeedbackVO) {
  openForm<FeedbackReplyRequest>({
    title: '回复意见反馈', initial: { status: 'REPLIED' },
    fields: [{ name: 'replyContent', label: '回复内容', type: 'textarea', required: true, maxLength: 3000 }],
    async submit(body) { await feedbackApi.reply(row.id, body); await reloadFeedback() },
    success: '回复已发送',
  })
}
function closeFeedback(row: FeedbackVO) {
  void runAction(async () => { await feedbackApi.reply(row.id, { status: 'CLOSED' }); await reloadFeedback() }, {
    confirm: '确认关闭这条已回复的反馈？', success: '反馈已关闭',
  })
}
</script>

<template>
  <PageHeading :title="canSeeFeedback ? '公告与反馈' : '场馆公告'" eyebrow="Community"
    :description="auth.isOffice ? '维护场馆公告，跟进会员意见与回复。' : isMember ? '阅读场馆公告，提交意见并查看回复。' : '查看场馆发布的最新消息。'">
    <template #actions>
      <el-button v-if="auth.isOffice" :icon="Plus" type="primary" @click="edit()">新建公告</el-button>
      <el-button v-if="isMember" :icon="ChatDotRound" type="primary" @click="submitFeedback">提交反馈</el-button>
    </template>
  </PageHeading>
  <section class="section-card office-panel portal-news">
    <div v-if="canSeeFeedback" class="toolbar split">
      <M3ConnectedGroup v-model="tab" :options="tabs" aria-label="公告与反馈" />
      <el-select v-if="auth.isOffice && tab === 'notices'" v-model="noticeStatus" placeholder="全部发布状态" aria-label="公告发布状态" clearable @change="searchNotices">
        <el-option v-for="item in choices(announcementStatuses)" :key="item.value" v-bind="item" />
      </el-select>
      <el-select v-if="tab === 'feedback'" v-model="feedbackStatus" placeholder="全部反馈状态" aria-label="反馈状态" clearable @change="searchFeedback">
        <el-option v-for="item in choices(feedbackStatuses)" :key="item.value" v-bind="item" />
      </el-select>
    </div>
    <template v-if="tab === 'notices'">
      <AnnouncementList expressive :rows="notices?.records ?? []" :loading="noticesLoading" :failed="noticesFailed">
        <template v-if="auth.isOffice" #actions="{ row }">
          <div class="page-actions">
            <el-tag :type="row.status === 'PUBLISHED' ? 'success' : 'info'">{{ announcementStatuses[row.status] }}</el-tag>
            <el-button text type="primary" @click="edit(row)">编辑</el-button>
            <el-button text type="primary" @click="updateNotice(row, { pinned: !row.pinned })">{{ row.pinned ? '取消置顶' : '置顶' }}</el-button>
            <el-button v-if="row.status === 'DRAFT'" text type="primary" @click="updateNotice(row, { status: 'PUBLISHED' })">发布</el-button>
            <el-button v-else text type="warning" @click="updateNotice(row, { status: 'DRAFT' }, '确认下线此公告？公告会保留为草稿。')">下线</el-button>
            <el-button text type="danger" @click="remove(row)">删除</el-button>
          </div>
        </template>
      </AnnouncementList>
      <PagePager v-model="noticePage" :page-size="noticeSize" :total="notices?.total ?? 0" />
    </template>
    <template v-else-if="canSeeFeedback">
      <OfficeRecords :loading="feedbackLoading" :failed="feedbackFailed" :empty="!feedback?.records.length"
        :empty-text="isMember ? '你还没有符合条件的反馈' : '暂无意见反馈'" @retry="searchFeedback">
        <article v-for="row in feedback?.records" :key="row.id" class="record-item feedback">
          <header class="split">
            <div class="office-label">
              <M3ShapeBadge :shape="states[row.status].shape" :variant="states[row.status].variant" :size="52" aria-hidden="true">
                <component :is="states[row.status].icon" />
              </M3ShapeBadge>
              <div>
                <span class="eyebrow">{{ row.category }} · {{ feedbackStatuses[row.status] }}</span>
                <h2>{{ row.title }}</h2>
              </div>
            </div>
            <time>{{ timestamp(row.createdAt) }}<template v-if="auth.isOffice"> · 会员 ID {{ row.memberId }}</template></time>
          </header>
          <p>{{ row.content }}</p>
          <section v-if="row.replyContent" class="response">
            <header class="split"><strong>场馆回复</strong><time>{{ timestamp(row.repliedAt) }}</time></header>
            <p>{{ row.replyContent }}</p>
          </section>
          <div v-if="auth.isOffice && row.status !== 'CLOSED'" class="page-actions stack-gap">
            <el-button v-if="row.status === 'PENDING'" type="primary" :icon="ChatDotRound" @click="reply(row)">回复反馈</el-button>
            <el-button v-else @click="closeFeedback(row)">关闭反馈</el-button>
          </div>
        </article>
      </OfficeRecords>
      <PagePager v-model="feedbackPage" :page-size="feedbackSize" :total="feedback?.total ?? 0" />
    </template>
  </section>
</template>

<style scoped>
.feedback h2 { font: var(--md-sys-typescale-title-medium-emphasized) }
.response {
  margin: 14px 0 0 clamp(8px, 5cqi, 60px);
  padding: 16px;
  border-radius: 6px 22px 22px;
  background: var(--md-sys-color-secondary-container);
  color: var(--md-sys-color-on-secondary-container);
}
.response p { color: inherit; margin-bottom: 0 }
.response time { color: inherit }
.feedback .page-actions { justify-content: flex-end }
</style>
