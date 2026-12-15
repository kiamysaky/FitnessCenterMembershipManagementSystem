import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import type { Pinia } from 'pinia'
import { ElMessage } from 'element-plus'
import { officeRoles, type Role } from '@/types/enums'
import { useAuthStore } from '@/stores/auth'
import { onSessionExpired } from '@/utils/request'
import { activeForm } from '@/utils/forms'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    roles?: readonly Role[]
    group?: string
    icon?: string
    guest?: boolean
  }
}

const office = officeRoles
const accounts = ['ADMIN'] as const
const officeViews: RouteRecordRaw[] = [
  { path: 'dashboard', name: 'dashboard', component: () => import('@/views/office/DashboardView.vue'), meta: { title: '经营看板', roles: office, group: '概览', icon: 'DataAnalysis' } },
  { path: 'members', name: 'members', component: () => import('@/views/office/MembersView.vue'), meta: { title: '会员档案', roles: office, group: '会员与卡务', icon: 'User' } },
  { path: 'card-plans', name: 'card-plans', component: () => import('@/views/office/CardPlansView.vue'), meta: { title: '卡种套餐', roles: office, group: '会员与卡务', icon: 'Tickets' } },
  { path: 'member-cards', name: 'member-cards', component: () => import('@/views/office/MemberCardsView.vue'), meta: { title: '会员卡务', roles: office, group: '会员与卡务', icon: 'CreditCard' } },
  { path: 'courses', name: 'courses', component: () => import('@/views/office/CoursesView.vue'), meta: { title: '团课库', roles: office, group: '课程与教练', icon: 'Collection' } },
  { path: 'schedules', name: 'schedules', component: () => import('@/views/office/SchedulesView.vue'), meta: { title: '团课排课', roles: office, group: '课程与教练', icon: 'Calendar' } },
  { path: 'coaches', name: 'coaches', component: () => import('@/views/office/CoachesView.vue'), meta: { title: '教练档案', roles: office, group: '课程与教练', icon: 'UserFilled' } },
  { path: 'private-trainings', name: 'private-trainings', component: () => import('@/views/shared/PrivateTrainingsView.vue'), meta: { title: '私教订单', roles: office, group: '课程与教练', icon: 'List' } },
  { path: 'stores', name: 'stores', component: () => import('@/views/office/StoresEquipmentsView.vue'), meta: { title: '门店与设备', roles: office, group: '场馆运营', icon: 'OfficeBuilding' } },
  { path: 'checkins', name: 'checkins', component: () => import('@/views/shared/CheckinsView.vue'), meta: { title: '入场签到', roles: office, group: '场馆运营', icon: 'CircleCheck' } },
  { path: 'finance', name: 'finance', component: () => import('@/views/shared/FinanceView.vue'), meta: { title: '收银与财务', roles: office, group: '场馆运营', icon: 'Wallet' } },
  { path: 'notices', name: 'notices', component: () => import('@/views/shared/NoticesFeedbackView.vue'), meta: { title: '公告与反馈', roles: office, group: '场馆运营', icon: 'ChatDotRound' } },
  { path: 'system', name: 'system', component: () => import('@/views/office/SystemAdminView.vue'), meta: { title: '系统治理', roles: accounts, group: '系统', icon: 'Setting' } },
]

export const workspaceRoutes = officeViews

export function createAppRouter(pinia: Pinia) {
  const auth = useAuthStore(pinia)
  const router = createRouter({
    history: createWebHistory(),
    scrollBehavior: () => ({ top: 0 }),
    routes: [
      { path: '/login', name: 'login', component: () => import('@/views/auth/AuthView.vue'), meta: { title: '管理后台登录', guest: true } },
      { path: '/register', redirect: '/login' },
      { path: '/', component: () => import('@/layout/MainLayout.vue'), children: workspaceRoutes },
      { path: '/:pathMatch(.*)*', redirect: '/' },
    ],
  })

  onSessionExpired(() => {
    const current = router.currentRoute.value
    auth.clearSession()
    activeForm.value = undefined
    if (current.matched.length && !current.meta.guest) {
      void router.replace({ name: 'login', query: { redirect: current.fullPath } })
    }
  })

  router.beforeEach(async (to) => {
    try { await auth.restore() } catch {
      // 请求或角色校验失败已提示，未恢复后台身份时只允许访问登录页。
    }
    if (!auth.isOffice) {
      if (to.meta.guest) return true
      return { name: 'login', query: to.path === '/' ? {} : { redirect: to.fullPath } }
    }
    if (to.meta.guest || to.path === '/') return '/dashboard'
    if (to.meta.roles && !auth.allows(to.meta.roles)) {
      ElMessage.warning('当前账号没有此页面的访问权限')
      return '/dashboard'
    }
  })

  router.afterEach((to, from, failure) => {
    if (failure) return
    if (to.path !== from.path) activeForm.value = undefined
    document.title = to.meta.title ? to.meta.title + ' · 健身中心' : '健身中心会员管理系统'
  })
  return router
}
