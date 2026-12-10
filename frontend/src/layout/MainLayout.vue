<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown, Bell, Calendar, ChatDotRound, CircleCheck, Collection, CreditCard, DataAnalysis,
  Histogram, House, List, Menu, Setting, Tickets, TrendCharts, User, UserFilled, Wallet,
} from '@element-plus/icons-vue'
import { authApi } from '@/api/auth'
import { notificationsApi } from '@/api/community'
import PagePager from '@/components/PagePager.vue'
import { workspaceRoutes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { roles } from '@/types/enums'
import type { ChangePasswordRequest, UpdateProfileRequest } from '@/types/requests'
import { timestamp } from '@/utils/format'
import { openForm, passwordRule, phoneRule, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const icons = { Bell, Calendar, ChatDotRound, CircleCheck, Collection, CreditCard, DataAnalysis, House,
  List, Setting, Tickets, TrendCharts, User, UserFilled, Wallet }
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const menuOpen = ref(false)
const messageOpen = ref(false)
const unreadOnly = ref(false)
const { data: messages, loading, failed, page, pageSize, reload, search } = usePage(
  (pagination) => notificationsApi.list({ ...pagination, unreadOnly: unreadOnly.value || undefined }),
)
const unread = computed(() => messages.value?.unreadCount ?? 0)
const groups = computed(() => {
  const visible = workspaceRoutes.filter((item) => item.meta?.roles && auth.allows(item.meta.roles))
  return Array.from(new Set(visible.map((item) => item.meta?.group)), (title) => ({
    title, items: visible.filter((item) => item.meta?.group === title),
  }))
})

watch(() => route.path, () => { menuOpen.value = false })
watch(unreadOnly, search)
let interval: number
onMounted(() => { interval = window.setInterval(() => {
  if (!document.hidden && auth.token) void reload()
}, 60000) })
onUnmounted(() => window.clearInterval(interval))

function showMessages() {
  messageOpen.value = true
  void reload()
}

function readMessage(id?: number) {
  void runAction(async () => {
    if (id == null) await notificationsApi.readAll()
    else await notificationsApi.read(id)
    await reload()
  })
}

function editProfile() {
  const user = auth.user
  if (!user) return
  openForm<UpdateProfileRequest>({
    title: '编辑个人资料', initial: { realName: user.realName, phone: user.phone ?? '', email: user.email ?? '', avatar: user.avatar ?? '' },
    fields: [
      { name: 'realName', label: '姓名', required: true, maxLength: 50 },
      { name: 'phone', label: '手机号', required: true, maxLength: 11, ...phoneRule },
      { name: 'email', label: '邮箱', maxLength: 254, pattern: /^[^\s@]+@[^\s@]+$/, patternMessage: '请输入有效的邮箱地址' },
      { name: 'avatar', label: '头像链接', maxLength: 500 },
    ],
    submit: auth.updateProfile, success: '个人资料已更新',
  })
}

function changePassword() {
  openForm<ChangePasswordRequest & { confirmation: string }>({
    title: '安全改密', initial: {},
    fields: [
      { name: 'oldPassword', label: '当前密码', type: 'password', required: true, maxLength: 72, span: true },
      { name: 'newPassword', label: '新密码', type: 'password', required: true, ...passwordRule, span: true },
      { name: 'confirmation', label: '确认新密码', type: 'password', required: true, ...passwordRule, span: true },
    ],
    validate: (body) => body.newPassword === body.confirmation ? undefined : '两次输入的新密码不一致',
    async submit({ oldPassword, newPassword }) {
      await authApi.password({ oldPassword, newPassword })
      auth.logout()
      await router.replace({ name: 'login' })
    },
    success: '密码已更新，请重新登录',
  })
}

function accountAction(command: string) {
  if (command === 'profile') editProfile()
  if (command === 'password') changePassword()
  if (command === 'logout') {
    auth.logout()
    void router.replace({ name: 'login' })
  }
}
</script>

<template>
  <div class="workspace">
    <button v-if="menuOpen" class="nav-overlay" type="button" aria-label="关闭导航" @click="menuOpen = false"></button>
    <aside class="sidebar" :class="{ 'sidebar-open': menuOpen }">
      <RouterLink to="/" class="brand-lockup"><span class="brand-icon"><Histogram /></span><span>健身中心<small>会员管理系统</small></span></RouterLink>
      <nav aria-label="主导航">
        <section v-for="group in groups" :key="group.title" class="nav-group">
          <h2>{{ group.title }}</h2>
          <RouterLink v-for="item in group.items" :key="item.path" :to="'/' + item.path" class="nav-item">
            <component :is="icons[item.meta?.icon as keyof typeof icons]" /><span>{{ item.meta?.title }}</span>
          </RouterLink>
        </section>
      </nav>
    </aside>
    <div class="workspace-main">
      <header class="topbar">
        <div class="topbar-title">
          <button class="icon-button menu-toggle" type="button" aria-label="打开导航" :aria-expanded="menuOpen" @click="menuOpen = !menuOpen"><Menu /></button>
          <span>{{ route.meta.group }}</span><b>/</b><strong>{{ route.meta.title }}</strong>
        </div>
        <div class="topbar-actions">
          <el-badge :value="unread" :max="99" :hidden="unread === 0">
            <button type="button" class="icon-button" :aria-label="'站内消息，未读 ' + unread + ' 条'" @click="showMessages"><Bell /></button>
          </el-badge>
          <el-tag v-if="auth.role" effect="light" class="role-label">{{ roles[auth.role] }}</el-tag>
          <el-dropdown trigger="click" @command="accountAction">
            <button type="button" class="account-button" aria-label="账号菜单">
              <span class="avatar">{{ auth.user?.realName?.slice(0, 1) || '健' }}</span><span class="account-name">{{ auth.user?.realName }}</span><ArrowDown class="inline-icon" />
            </button>
            <template #dropdown><el-dropdown-menu>
              <el-dropdown-item command="profile">编辑个人资料</el-dropdown-item>
              <el-dropdown-item command="password">安全改密</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu></template>
          </el-dropdown>
        </div>
      </header>
      <main class="workspace-content"><RouterView :key="String(route.name)" /></main>
    </div>
    <el-dialog v-model="messageOpen" title="站内消息" width="min(620px, 94vw)">
      <div class="toolbar split">
        <el-checkbox v-model="unreadOnly">仅看未读</el-checkbox>
        <el-button :disabled="!unread" @click="readMessage()">一键已读</el-button>
      </div>
      <section v-loading="loading" class="message-list">
        <el-alert v-if="failed" type="error" title="消息加载失败" show-icon :closable="false" />
        <el-empty v-else-if="!messages?.records.length" :image-size="64" description="暂无消息" />
        <article v-for="message in messages?.records" :key="message.id" class="record-item">
          <div class="split"><strong>{{ message.title }}</strong><el-tag v-if="!message.isRead" size="small" type="warning">未读</el-tag></div>
          <p>{{ message.content }}</p>
          <div class="split"><time>{{ timestamp(message.createdAt) }}</time>
            <el-button v-if="!message.isRead" text type="primary" @click="readMessage(message.id)">标为已读</el-button>
          </div>
        </article>
      </section>
      <PagePager v-model="page" :total="messages?.total ?? 0" :page-size="pageSize" />
    </el-dialog>
  </div>
</template>
