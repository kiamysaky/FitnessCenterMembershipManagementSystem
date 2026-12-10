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

const coach = ['COACH'] as const
const member = ['MEMBER'] as const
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
  { path: 'checkins', name: 'checkins', component: () => import('@/views/shared/CheckinsView.vue'), meta: { title: '入场签到', roles: office, group: '场馆运营', icon: 'CircleCheck' } },
  { path: 'finance', name: 'finance', component: () => import('@/views/shared/FinanceView.vue'), meta: { title: '收银与财务', roles: office, group: '场馆运营', icon: 'Wallet' } },
  { path: 'notices', name: 'notices', component: () => import('@/views/shared/NoticesFeedbackView.vue'), meta: { title: '公告与反馈', roles: office, group: '场馆运营', icon: 'ChatDotRound' } },
  { path: 'system', name: 'system', component: () => import('@/views/office/SystemAdminView.vue'), meta: { title: '系统治理', roles: accounts, group: '系统', icon: 'Setting' } },
]

const coachViews: RouteRecordRaw[] = [
  { path: 'coach', name: 'coach', component: () => import('@/views/coach/CoachWorkbenchView.vue'), meta: { title: '教练总览', roles: coach, group: '教练工作台', icon: 'DataAnalysis' } },
  { path: 'coach/schedules', name: 'coach-schedules', component: () => import('@/views/office/SchedulesView.vue'), meta: { title: '我的团课', roles: coach, group: '教练工作台', icon: 'Calendar' } },
  { path: 'coach/private-trainings', name: 'coach-private', component: () => import('@/views/shared/PrivateTrainingsView.vue'), meta: { title: '我的私教', roles: coach, group: '教练工作台', icon: 'List' } },
  { path: 'coach/students', name: 'coach-students', component: () => import('@/views/coach/StudentsView.vue'), meta: { title: '我的学员', roles: coach, group: '教练工作台', icon: 'User' } },
  { path: 'coach/notices', name: 'coach-notices', component: () => import('@/views/shared/NoticesFeedbackView.vue'), meta: { title: '场馆公告', roles: coach, group: '场馆', icon: 'Bell' } },
]

const memberViews: RouteRecordRaw[] = [
  { path: 'member', name: 'member', component: () => import('@/views/member/MemberHomeView.vue'), meta: { title: '我的首页', roles: member, group: '会员中心', icon: 'House' } },
  { path: 'member/courses', name: 'member-courses', component: () => import('@/views/member/CourseHallView.vue'), meta: { title: '团课选课', roles: member, group: '训练与健康', icon: 'Calendar' } },
  { path: 'member/private-trainings', name: 'member-private', component: () => import('@/views/shared/PrivateTrainingsView.vue'), meta: { title: '我的私教', roles: member, group: '训练与健康', icon: 'List' } },
  { path: 'member/metrics', name: 'member-metrics', component: () => import('@/views/member/MyMetricsView.vue'), meta: { title: '我的体测', roles: member, group: '训练与健康', icon: 'TrendCharts' } },
  { path: 'member/checkins', name: 'member-checkins', component: () => import('@/views/shared/CheckinsView.vue'), meta: { title: '我的签到', roles: member, group: '会员服务', icon: 'CircleCheck' } },
  { path: 'member/bills', name: 'member-bills', component: () => import('@/views/shared/FinanceView.vue'), meta: { title: '消费账单', roles: member, group: '会员服务', icon: 'Wallet' } },
  { path: 'member/notices', name: 'member-notices', component: () => import('@/views/shared/NoticesFeedbackView.vue'), meta: { title: '公告与反馈', roles: member, group: '会员服务', icon: 'ChatDotRound' } },
]

export const workspaceRoutes = [...officeViews, ...coachViews, ...memberViews]
const home: Record<Role, string> = { ADMIN: '/dashboard', STAFF: '/dashboard', COACH: '/coach', MEMBER: '/member' }

export function createAppRouter(pinia: Pinia) {
  const auth = useAuthStore(pinia)
  const router = createRouter({
    history: createWebHistory(),
    scrollBehavior: () => ({ top: 0 }),
    routes: [
      { path: '/login', name: 'login', component: () => import('@/views/auth/AuthView.vue'), meta: { title: '登录', guest: true } },
      { path: '/register', name: 'register', component: () => import('@/views/auth/AuthView.vue'), meta: { title: '会员注册', guest: true } },
      { path: '/', component: () => import('@/layout/MainLayout.vue'), children: workspaceRoutes },
      { path: '/:pathMatch(.*)*', redirect: '/' },
    ],
  })

  onSessionExpired(() => {
    const current = router.currentRoute.value
    auth.logout()
    activeForm.value = undefined
    if (current.matched.length && !current.meta.guest) {
      void router.replace({ name: 'login', query: { redirect: current.fullPath } })
    }
  })

  router.beforeEach(async (to) => {
    try { await auth.restore() } catch {
      if (!to.meta.guest) return { name: 'login', query: { redirect: to.fullPath } }
    }
    if (to.meta.guest) return auth.role ? home[auth.role] : true
    if (!auth.role) return { name: 'login', query: to.path === '/' ? {} : { redirect: to.fullPath } }
    if (to.path === '/') return home[auth.role]
    if (to.meta.roles && !auth.allows(to.meta.roles)) {
      ElMessage.warning('当前账号没有此页面的访问权限')
      return home[auth.role]
    }
  })

  router.afterEach((to, from, failure) => {
    if (failure) return
    if (to.path !== from.path) activeForm.value = undefined
    document.title = to.meta.title ? to.meta.title + ' · 健身中心' : '健身中心会员管理系统'
  })
  return router
}
