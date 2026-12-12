<script setup lang="ts">
import { computed } from 'vue'
import {
  Bell, Calendar, ChatDotRound, CircleCheck, Collection, CreditCard, DataAnalysis,
  House, List, Setting, Tickets, TrendCharts, User, UserFilled, Wallet,
} from '@element-plus/icons-vue'
import M3ShapeBadge from './m3/M3ShapeBadge.vue'
import { workspaceRoutes } from '@/router'
import { useAuthStore } from '@/stores/auth'

const emit = defineEmits<{ navigate: [] }>()
const icons = { Bell, Calendar, ChatDotRound, CircleCheck, Collection, CreditCard, DataAnalysis, House,
  List, Setting, Tickets, TrendCharts, User, UserFilled, Wallet }
const auth = useAuthStore()
const groups = computed(() => {
  const visible = workspaceRoutes.filter((item) => item.meta?.roles && auth.allows(item.meta.roles))
  return Array.from(new Set(visible.map((item) => item.meta?.group)), (title) => ({
    title, items: visible.filter((item) => item.meta?.group === title),
  }))
})
</script>
<template>
  <RouterLink to="/" class="brand-lockup" @click="emit('navigate')">
    <M3ShapeBadge shape="Clover4Leaf" variant="primary" :size="52" aria-hidden="true">
      <svg viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" fill="none">
        <path d="M2 10v4M6 7v10M18 7v10M22 10v4M6 12h12" transform="rotate(-35 12 12)" />
      </svg>
    </M3ShapeBadge>
    <span>健身中心<small>会员管理系统</small></span>
  </RouterLink>
  <nav aria-label="主导航">
    <section v-for="group in groups" :key="group.title" class="nav-group">
      <h2>{{ group.title }}</h2>
      <RouterLink v-for="item in group.items" :key="item.path" :to="'/' + item.path" class="nav-item" @click="emit('navigate')">
        <component :is="icons[item.meta?.icon as keyof typeof icons]" /><span>{{ item.meta?.title }}</span>
      </RouterLink>
    </section>
  </nav>
</template>
