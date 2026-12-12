<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, Bell, Check, Brush, Moon, Sunny, Expand, User, Lock, SwitchButton } from '@element-plus/icons-vue'
import { ElPopover } from 'element-plus'
import M3PolygonButton from '@/components/m3/M3PolygonButton.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3LoadingIndicator from '@/components/m3/M3LoadingIndicator.vue'
import NavigationPanel from '@/components/NavigationPanel.vue'
import { presets, useThemeStore } from '@/stores/theme'
import { authApi } from '@/api/auth'
import { notificationsApi } from '@/api/community'
import PagePager from '@/components/PagePager.vue'
import { useAuthStore } from '@/stores/auth'
import { roles } from '@/types/enums'
import type { ChangePasswordRequest, UpdateProfileRequest } from '@/types/requests'
import { timestamp } from '@/utils/format'
import { openForm, passwordRule, phoneRule, runAction } from '@/utils/forms'
import { usePage } from '@/utils/query'

const auth = useAuthStore()
const theme = useThemeStore()
const paletteOpen = ref(false)
const filters = [{ value: false, label: '全部' }, { value: true, label: '仅未读' }]
const roleShapes = { ADMIN: 'Cookie9Sided', STAFF: 'Gem', COACH: 'Sunny', MEMBER: 'Flower' } as const
const router = useRouter()
const route = useRoute()
const menuOpen = ref(false)
const messageOpen = ref(false)
const unreadOnly = ref(false)
const { data: messages, loading, failed, page, pageSize, reload, search } = usePage(
  (pagination) => notificationsApi.list({ ...pagination, unreadOnly: unreadOnly.value || undefined }),
)
const unread = computed(() => messages.value?.unreadCount ?? 0)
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
    <aside class="sidebar"><NavigationPanel /></aside>
    <el-drawer v-model="menuOpen" direction="ltr" size="min(280px, 92vw)" :with-header="false"
      title="主导航" class="navigation-drawer" destroy-on-close>
      <NavigationPanel @navigate="menuOpen = false" />
    </el-drawer>
    <div class="workspace-main">
      <header class="topbar">
        <div class="topbar-title">
          <M3PolygonButton class="menu-toggle" aria-label="打开导航" :active="menuOpen" @click="menuOpen = true">
            <Expand />
          </M3PolygonButton>
          <span>{{ route.meta.group }}</span><b>/</b><strong>{{ route.meta.title }}</strong>
        </div>
        <div class="topbar-actions">
          <ElPopover v-model:visible="paletteOpen" trigger="click" placement="bottom-end" :width="300"
            popper-class="theme-popover" :show-arrow="false">
            <template #reference>
              <M3PolygonButton idle-shape="Squircle" hover-shape="Cookie4Sided" active-shape="Clover4Leaf"
                :active="paletteOpen" aria-label="主题色盘" title="主题色盘"><Brush /></M3PolygonButton>
            </template>
            <p class="eyebrow">Material You</p>
            <h2>主题色盘</h2>
            <div class="swatches" role="group" aria-label="预设色相">
              <button v-for="preset in presets" :key="preset.hue" type="button"
                :aria-label="preset.name" :title="preset.name" :aria-pressed="theme.seedHue === preset.hue"
                :style="{ '--swatch': preset.hue }" @click="theme.setHue(preset.hue)">
                <Check v-if="theme.seedHue === preset.hue" />
              </button>
            </div>
            <label class="split" for="theme-hue">自定义色相 <output>{{ theme.seedHue }}°</output></label>
            <input id="theme-hue" type="range" min="0" max="359" :value="theme.seedHue"
              @input="theme.setHue(($event.target as HTMLInputElement).valueAsNumber)" />
          </ElPopover>
          <M3PolygonButton idle-shape="Circle" hover-shape="Cookie6Sided" active-shape="Sunny" variant="surface"
            :active="theme.dark" :aria-label="theme.dark ? '切换浅色模式' : '切换深色模式'"
            :title="theme.dark ? '切换浅色模式' : '切换深色模式'" @click="theme.toggleDark">
            <Sunny v-if="theme.dark" /><Moon v-else />
          </M3PolygonButton>
          <el-badge :value="unread" :max="99" :hidden="unread === 0">
            <M3PolygonButton idle-shape="Squircle" hover-shape="Cookie6Sided" active-shape="Cookie6Sided"
              :active="messageOpen" variant="surface" :aria-label="'站内消息，未读 ' + unread + ' 条'"
              title="站内消息" @click="showMessages"><Bell /></M3PolygonButton>
          </el-badge>
          <el-dropdown trigger="click" @command="accountAction">
            <button type="button" class="account-button" aria-label="账号菜单">
              <M3ShapeBadge :shape="auth.role && roleShapes[auth.role]" variant="tertiary" :size="44">
                {{ auth.user?.realName?.slice(0, 1) || '健' }}
              </M3ShapeBadge>
              <span class="account-name">{{ auth.user?.realName }}<small v-if="auth.role">{{ roles[auth.role] }}</small></span>
              <ArrowDown class="inline-icon" />
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile" :icon="User">编辑个人资料</el-dropdown-item>
                <el-dropdown-item command="password" :icon="Lock">安全改密</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <main class="workspace-content"><RouterView :key="String(route.name)" /></main>
    </div>
    <el-drawer v-model="messageOpen" title="站内消息" size="min(480px, 100vw)" destroy-on-close>
      <div class="toolbar split">
        <M3ConnectedGroup v-model="unreadOnly" :options="filters" aria-label="消息筛选" />
        <el-button :disabled="!unread || loading" @click="readMessage()">一键已读</el-button>
      </div>
      <section class="message-list" :aria-busy="loading">
        <M3LoadingIndicator v-if="loading" class="load-center" contained />
        <el-alert v-else-if="failed" type="error" title="消息加载失败" show-icon :closable="false" />
        <el-empty v-else-if="!messages?.records.length" :image-size="64" description="暂无消息" />
        <template v-else>
          <article v-for="message in messages.records" :key="message.id" class="record-item">
            <div class="split"><strong>{{ message.title }}</strong><el-tag v-if="!message.isRead" size="small" type="warning">未读</el-tag></div>
            <p>{{ message.content }}</p>
            <div class="split"><time>{{ timestamp(message.createdAt) }}</time>
              <el-button v-if="!message.isRead" text type="primary" @click="readMessage(message.id)">标为已读</el-button>
            </div>
          </article>
        </template>
      </section>
      <PagePager v-model="page" :total="messages?.total ?? 0" :page-size="pageSize" />
    </el-drawer>
  </div>
</template>
