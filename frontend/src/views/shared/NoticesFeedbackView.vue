<script setup lang="ts">
import { ref } from 'vue'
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
  <PageHeading :title="canSeeFeedback ? '公告与反馈' : '场馆公告'"
    :description="auth.isOffice ? '维护场馆公告，跟进会员意见与回复。' : canSeeFeedback ? '阅读场馆公告，提交意见并查看回复。' : '查看场馆发布的最新消息。'">
    <template #actions>
      <el-button v-if="auth.isOffice" type="primary" @click="edit()">新建公告</el-button>
      <el-button v-if="isMember" type="primary" @click="submitFeedback">提交反馈</el-button>
    </template>
  </PageHeading>
  <section class="section-card">
    <el-tabs v-if="canSeeFeedback" v-model="tab">
      <el-tab-pane label="场馆公告" name="notices" />
      <el-tab-pane :label="isMember ? '我的反馈' : '意见反馈'" name="feedback" />
    </el-tabs>
    <template v-if="tab === 'notices'">
      <div v-if="auth.isOffice" class="toolbar">
        <el-select v-model="noticeStatus" placeholder="全部发布状态" aria-label="公告发布状态" clearable @change="searchNotices">
          <el-option v-for="item in choices(announcementStatuses)" :key="item.value" v-bind="item" />
        </el-select>
      </div>
      <AnnouncementList :rows="notices?.records ?? []" :loading="noticesLoading" :failed="noticesFailed">
        <template v-if="auth.isOffice" #actions="{ row }">
          <div class="toolbar">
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
    <template v-else>
      <div class="toolbar">
        <el-select v-model="feedbackStatus" placeholder="全部反馈状态" aria-label="反馈状态" clearable @change="searchFeedback">
          <el-option v-for="item in choices(feedbackStatuses)" :key="item.value" v-bind="item" />
        </el-select>
      </div>
      <div v-loading="feedbackLoading">
        <el-alert v-if="feedbackFailed" title="反馈加载失败" show-icon type="error" :closable="false" />
        <el-empty v-else-if="!feedback?.records.length" description="暂无意见反馈" :image-size="64" />
        <article v-for="row in feedback?.records" :key="row.id" class="record-item">
          <div class="split">
            <strong>{{ row.title }}</strong>
            <el-tag :type="row.status === 'PENDING' ? 'warning' : row.status === 'REPLIED' ? 'success' : 'info'">{{ feedbackStatuses[row.status] }}</el-tag>
          </div>
          <p>{{ row.content }}</p>
          <time>{{ row.category }} · {{ timestamp(row.createdAt) }}<template v-if="auth.isOffice"> · 会员 ID {{ row.memberId }}</template></time>
          <div v-if="row.replyContent" class="feedback-reply"><strong>场馆回复</strong><p>{{ row.replyContent }}</p><time>{{ timestamp(row.repliedAt) }}</time></div>
          <div v-if="auth.isOffice && row.status !== 'CLOSED'" class="toolbar stack-gap">
            <el-button v-if="row.status === 'PENDING'" type="primary" @click="reply(row)">回复反馈</el-button>
            <el-button v-else @click="closeFeedback(row)">关闭反馈</el-button>
          </div>
        </article>
      </div>
      <PagePager v-model="feedbackPage" :page-size="feedbackSize" :total="feedback?.total ?? 0" />
    </template>
  </section>
</template>
