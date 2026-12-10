<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, Histogram } from '@element-plus/icons-vue'
import FieldEditor from '@/components/FieldEditor.vue'
import { authApi } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { fieldErrors, registerFields, type Fields } from '@/utils/forms'
import type { LoginRequest, RegisterRequest } from '@/types/requests'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const registering = computed(() => route.name === 'register')
const login = reactive({ account: '', password: '' })
const registration = reactive({ username: '', password: '', realName: '', phone: '' })
const errors = ref<Record<string, string>>({})
const busy = ref(false)
const fields: Fields<LoginRequest> = [
  { name: 'account', label: '用户名或手机号', required: true, maxLength: 50, span: true, placeholder: '请输入用户名或手机号' },
  { name: 'password', label: '密码', required: true, type: 'password', maxLength: 72, span: true, placeholder: '请输入密码' },
]
const demos = [{ account: 'admin', name: '管理员' }, { account: 'staff', name: '前台' },
  { account: 'coach1', name: '教练' }, { account: 'member1', name: '会员' }]

watch(registering, () => { errors.value = {} })

async function fillDemo(account: string) {
  if (registering.value) await router.push({ name: 'login' })
  Object.assign(login, { account, password: '123456' })
  errors.value = {}
}

async function submit() {
  if (busy.value) return
  const create = registering.value
  errors.value = create ? fieldErrors(registration, registerFields) : fieldErrors(login, fields)
  if (Object.keys(errors.value).length) return
  busy.value = true
  try {
    if (create) {
      const body: RegisterRequest = {
        ...registration, username: registration.username.trim(), realName: registration.realName.trim(), phone: registration.phone.trim(),
      }
      await authApi.register(body)
      login.account = body.username
      login.password = ''
      Object.assign(registration, { username: '', password: '', realName: '', phone: '' })
      ElMessage.success('会员账号已创建，请登录')
      await router.replace({ name: 'login' })
    } else {
      await auth.login({ account: login.account.trim(), password: login.password })
      const redirect = route.query.redirect
      const target = typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')
        && !router.resolve(redirect).meta.guest ? redirect : '/'
      await router.replace(target)
    }
  } catch {
    // 请求错误由拦截器显示。
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <main class="auth-shell">
    <aside class="auth-brand">
      <div class="brand-lockup"><span class="brand-icon"><Histogram /></span><span>健身中心</span></div>
      <div class="auth-intro">
        <h1>健身中心<br />会员管理系统</h1>
        <p>管理会员与场馆运营，安排教练授课，预约每一次训练。</p>
      </div>
      <div class="auth-decoration" aria-hidden="true"><i></i><i></i><i></i><i></i></div>
    </aside>
    <section class="auth-main">
      <div class="auth-card">
        <h2>{{ registering ? '创建会员账号' : '欢迎回来' }}</h2>
        <p>{{ registering ? '填写资料即可注册健身中心会员。' : '登录后进入您的工作台或会员中心。' }}</p>
        <el-form label-position="top" @submit.prevent="submit">
          <FieldEditor v-if="registering" :model="registration" :fields="registerFields" :errors="errors" />
          <FieldEditor v-else :model="login" :fields="fields" :errors="errors" />
          <el-button class="auth-submit" type="primary" native-type="submit" :loading="busy">
            {{ registering ? '注册会员' : '登录' }} <ArrowRight v-if="!busy" class="inline-icon" />
          </el-button>
        </el-form>
        <div class="auth-switch">
          {{ registering ? '已有账号？' : '还没有会员账号？' }}
          <RouterLink :to="{ name: registering ? 'login' : 'register' }">{{ registering ? '返回登录' : '注册会员' }}</RouterLink>
        </div>
        <div class="demo-section">
          <strong>演示账号</strong>
          <div class="demo-grid">
            <button v-for="demo in demos" :key="demo.account" type="button" :disabled="busy" @click="fillDemo(demo.account)">
              <span>{{ demo.name }}</span><small>{{ demo.account }}</small>
            </button>
          </div>
        </div>
      </div>
    </section>
  </main>
</template>
