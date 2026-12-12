<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Avatar, Calendar, Check, CreditCard, Lock, Medal, Moon, Phone, Right,
  Service, Sunny, TrendCharts, User, UserFilled,
} from '@element-plus/icons-vue'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3LoadingIndicator from '@/components/m3/M3LoadingIndicator.vue'
import M3PolygonButton from '@/components/m3/M3PolygonButton.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import { authApi } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { presets, useThemeStore } from '@/stores/theme'
import { fieldErrors, registerFields, type Fields } from '@/utils/forms'
import { M3Shapes } from '@/utils/m3Shapes'
import type { LoginRequest, RegisterRequest } from '@/types/requests'

const auth = useAuthStore()
const theme = useThemeStore()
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
const modes = computed(() => [
  { value: false, label: '登录', disabled: busy.value },
  { value: true, label: '注册', disabled: busy.value },
])
const formFields = computed(() => registering.value ? registerFields : fields)
const model = computed<Record<string, string>>(() => registering.value ? registration : login)
const fieldIcons = { account: User, username: User, password: Lock, realName: Avatar, phone: Phone }
const autocomplete = computed(() => ({
  account: 'username', username: 'username', realName: 'name', phone: 'tel',
  password: registering.value ? 'new-password' : 'current-password',
}))
const demos = [
  { account: 'admin', name: '管理员', shape: 'SoftBurst', icon: Medal, variant: 'tonal' },
  { account: 'staff', name: '前台', shape: 'Cookie6Sided', icon: Service, variant: 'surface' },
  { account: 'coach1', name: '教练', shape: 'Clover4Leaf', icon: Avatar, variant: 'warning' },
  { account: 'member1', name: '会员', shape: 'Sunny', icon: UserFilled, variant: 'tertiary' },
] as const
const demoPassword = '123456'
const activeDemo = computed(() => !registering.value && login.password === demoPassword ? login.account : '')
const highlights = [
  { label: '会员卡务', icon: CreditCard },
  { label: '课程预约', icon: Calendar },
  { label: '体测趋势', icon: TrendCharts },
]

// 页面模式由路由决定，使浏览器前进、后退与连接按钮始终同步。
function changeMode(register: boolean) {
  if (register !== registering.value) void router.push({ name: register ? 'register' : 'login' })
}

watch(registering, () => { errors.value = {} })

async function fillDemo(account: string) {
  if (registering.value) await router.push({ name: 'login' })
  Object.assign(login, { account, password: demoPassword })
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
    <div class="auth-layout">
      <aside class="auth-brand" aria-labelledby="brand-title">
        <div class="brand-copy">
          <div class="brand-lockup" aria-hidden="true">
            <M3ShapeBadge shape="Clover4Leaf" variant="primary" :size="48">
              <svg viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" fill="none">
                <path d="M2 10v4M6 7v10M18 7v10M22 10v4M6 12h12" transform="rotate(-35 12 12)" />
              </svg>
            </M3ShapeBadge>
            Fitness Center
          </div>
          <h1 id="brand-title">健身中心<span>会员管理系统</span></h1>
        </div>

        <!-- 用同一坐标系绘制几何背景、跑道与运动员，缩放时保持图层对齐。 -->
        <svg v-once class="track" viewBox="0 0 640 460" aria-hidden="true">
          <path :d="M3Shapes.getPath('Cookie9Sided')" transform="translate(114 29) scale(3.58)" fill="var(--lilac)" />
          <path :d="M3Shapes.getPath('Arch')" transform="translate(423 151) rotate(-16 135 135) scale(2.7)" fill="var(--rose)" />
          <path :d="M3Shapes.getPath('Clover4Leaf')" transform="translate(-54 98) rotate(18 99 99) scale(1.98)" fill="var(--mint)" />
          <path :d="M3Shapes.getPath('Sunny')" class="sun" transform="translate(494 -121) scale(1.33)" fill="var(--gold)" />
          <path :d="M3Shapes.getPath('SoftBurst')" transform="translate(524 233) scale(.87)" fill="var(--violet)" />
          <g fill="none" stroke="var(--chalk)" stroke-width="2" opacity=".78">
            <path d="M-45 276Q345 483 697 35M-45 303Q345 510 697 62M-45 330Q345 537 697 89" />
          </g>
          <path fill="var(--violet)" transform="translate(0 40)" d="M92 26q2 21 22 23-20 2-22 24-3-22-23-24 20-2 23-23M125 8q2 12 13 13-11 1-13 14-1-13-13-14 12-1 13-13" />
          <path fill="var(--chalk)" d="M553 127q3 26 27 29-24 3-27 29-3-26-28-29 25-3 28-29M186 155q2 18 19 20-17 2-19 20-2-18-20-20 18-2 20-20" />
          <g stroke="var(--chalk)" stroke-width="5" stroke-linecap="round">
            <path d="M147 116h70m-46 15h26m-77 80h106m-147 0h23m186 64h47" />
          </g>

          <!-- 远侧手臂与后蹬腿 -->
          <path fill="var(--skin-shadow)" d="M397 51q14-17 28 4l34 52 51-29 11-17 19-3q6 1 2 6l-12 4 15 2q7 3 3 10l-7 10-20 3-55 46q-13 11-24 0l-52-47Z" />
          <path fill="var(--night)" d="M282 160l63 34-117 98q-10 11-28 7L86 263l9-25 109 16Z" />
          <path fill="var(--violet)" d="M297 175l-88 92-98-20 88 7 76-91Z" />
          <path fill="var(--chalk)" d="M101 239l-8 26-24-8 7-25Z" />
          <path fill="var(--rose)" d="M81 233q-12 12 6 29l-21 23-9 30q-3 9-15 4l-4-9 15-76q2-11 12-7Z" />
          <path fill="var(--chalk)" d="M58 225l-16 86q-1 6 6 10-18 1-16-12l14-77q2-10 12-7" />
          <path stroke="var(--night)" stroke-width="3" d="M64 268l15 7m-20 2 15 7" />

          <!-- 马尾、侧脸与耳机 -->
          <path fill="var(--night)" d="M437-8c-18-54-53-8-83-52q-5 43 43 51-12 5-27 2 21 20 60 18Z" />
          <path fill="none" stroke="var(--violet)" stroke-width="4" d="M419-16q-34-3-48-19" />
          <path fill="var(--skin)" d="M429 7l35-19 13 10 1 13 7 13-7 2q-1 19-10 17l-17-4-26 29-29-20 26-17Z" />
          <path fill="var(--skin-shadow)" d="M423 12l36 5-8 22-11 13-15-20-16 6Z" />
          <path fill="var(--night)" d="M422 32c-32-24-3-71 34-61q21 5 26 26l-28 7q-5 15-32 28" />
          <path fill="none" stroke="var(--night)" stroke-width="2.5" stroke-linecap="round" d="M468 10l6-2m-2 8v2m6 13h-5" />
          <path fill="none" stroke="var(--gold)" stroke-width="6" d="M429-19q17-7 17 31" />
          <circle cx="445" cy="14" r="13" fill="var(--gold)" />
          <circle cx="445" cy="14" r="7" fill="var(--violet)" />

          <!-- 运动背心与摆臂 -->
          <path fill="var(--skin)" d="M334 100l55 24-39 48-61-21Z" />
          <path fill="var(--skin-shadow)" d="M329 111l19-10 41 23-9 11Z" />
          <path fill="var(--violet)" d="M322 110c28-43 43-83 86-74l23 19q-12 13-4 31 8 24-28 32l-12 13Z" />
          <path fill="var(--night)" d="M322 110l9-14 63 23-7 12Z" />
          <path fill="var(--chalk)" d="M394 49q-8 36-46 43 31 1 46-18Z" />
          <path fill="var(--skin)" d="M399 49q11 19-13 26l-83 14-50 56-8 22q-4 6-7 0l1-13-13 16q-6 6-9 0l-2-11 8-19 14-9 45-64q5-8 17-10l76-16q16-4 24 8Z" />
          <path fill="var(--skin-shadow)" d="M295 80l99-9q-5 5-17 7l-74 11-50 56-8-3Z" />
          <path fill="var(--night)" d="M241 126l17 15 8-10-17-15Z" />
          <circle cx="254" cy="128" r="7" fill="var(--gold)" />

          <!-- 前腿与跑鞋 -->
          <path fill="var(--night)" d="M296 130l62 22 95-4q33 0 24 32l-48 135-25-5q1-50 17-103l-114 9q-41-4-40-44Z" />
          <path fill="var(--violet)" d="M276 159l19-25 61 21 97-4q29 0 19 30l-38 103 23-103q3-13-12-11l-140 17q-27 2-29-28" />
          <path fill="none" stroke="var(--chalk)" stroke-width="3" d="M284 145q1 22 30 21l42-4" />
          <path fill="var(--chalk)" d="M405 301l28 5-8 25-25-3Z" />
          <path fill="var(--rose)" d="M401 315q13 13 29-1l21 19 30 10q9 4 5 13l-92-9Z" />
          <path fill="var(--chalk)" d="M394 340l93 11q2 12-15 10l-80-10Z" />
          <path stroke="var(--night)" stroke-width="3" d="M443 322l-11 12m20-6-10 10" />
        </svg>
        <ul class="highlights">
          <li v-for="feature in highlights" :key="feature.label">
            <component :is="feature.icon" aria-hidden="true" />{{ feature.label }}
          </li>
        </ul>
      </aside>

      <section class="auth-card" aria-labelledby="auth-title">
        <header class="auth-tools">
          <M3ConnectedGroup :model-value="registering" :options="modes" aria-label="登录或注册"
            @update:model-value="changeMode" />
          <div class="appearance">
            <div role="group" class="palette" aria-label="主题色">
              <button v-for="preset in presets" :key="preset.hue" type="button"
                :style="{ '--hue': preset.hue }" :title="preset.name" :aria-label="preset.name"
                :aria-pressed="theme.seedHue === preset.hue" @click="theme.setHue(preset.hue)">
                <Check v-if="theme.seedHue === preset.hue" aria-hidden="true" />
              </button>
            </div>
            <M3PolygonButton idle-shape="Circle" hover-shape="SoftBurst" active-shape="Cookie9Sided"
              variant="surface" :active="theme.dark" aria-label="深色模式"
              :title="theme.dark ? '切换到浅色模式' : '切换到深色模式'" @click="theme.toggleDark">
              <Sunny v-if="theme.dark" aria-hidden="true" />
              <Moon v-else aria-hidden="true" />
            </M3PolygonButton>
          </div>
        </header>

        <div class="auth-heading">
          <p class="eyebrow">{{ registering ? 'Member registration' : 'Account login' }}</p>
          <h2 id="auth-title">{{ registering ? '创建会员账号' : '欢迎回来' }}</h2>
          <p class="muted">{{ registering ? '填写资料即可注册健身中心会员。' : '登录后进入您的工作台或会员中心。' }}</p>
        </div>

        <el-form label-position="top" :aria-busy="busy" @submit.prevent="submit">
          <div :key="route.name" class="auth-fields">
            <el-form-item v-for="field in formFields" :key="field.name" :label="field.label"
              :error="errors[field.name]" :class="{ wide: field.span }">
              <el-input v-model="model[field.name]" :name="field.name" :prefix-icon="fieldIcons[field.name]"
                :type="field.type || 'text'" :show-password="field.type === 'password'"
                :maxlength="field.maxLength" :minlength="field.minLength"
                :placeholder="field.placeholder || '请输入' + field.label"
                :inputmode="field.name === 'phone' ? 'tel' : undefined"
                :autocomplete="autocomplete[field.name]"
                aria-required="true" :aria-invalid="!!errors[field.name]"
                @input="delete errors[field.name]" />
            </el-form-item>
          </div>
          <button class="auth-submit" type="submit" :disabled="busy">
            <M3LoadingIndicator v-if="busy" :size="26" />
            {{ registering ? '注册会员' : '登录' }}
            <Right v-if="!busy" aria-hidden="true" />
          </button>
        </el-form>

        <section class="demo-section" aria-labelledby="demo-heading">
          <div class="split">
            <h3 id="demo-heading">演示账号</h3>
            <span>点击角色一键填充</span>
          </div>
          <div class="demo-grid">
            <button v-for="demo in demos" :key="demo.account" type="button" :disabled="busy"
              :aria-pressed="activeDemo === demo.account" @click="fillDemo(demo.account)">
              <M3ShapeBadge :shape="activeDemo === demo.account ? 'Circle' : demo.shape"
                :variant="demo.variant" :size="40" aria-hidden="true">
                <Check v-if="activeDemo === demo.account" />
                <component :is="demo.icon" v-else />
              </M3ShapeBadge>
              {{ demo.name }}
              <small>{{ demo.account }}</small>
            </button>
          </div>
        </section>
      </section>
    </div>
  </main>
</template>

<style scoped>
.auth-shell {
  min-height: 100dvh;
  display: grid;
  place-items: center;
  padding: 16px clamp(16px, 3vw, 52px);
  background-color: var(--md-sys-color-surface-container-low);
  transition: background-color var(--effects);
}
.auth-layout {
  width: min(100%, 1224px);
  display: grid;
  grid-template-columns: minmax(0, 1.18fr) minmax(460px, 1fr);
  gap: clamp(18px, 2vw, 32px);
}
.auth-brand {
  --violet: hsl(var(--seed-h) 75% 52%);
  --lilac: hsl(var(--seed-h) 90% 75%);
  --rose: hsl(var(--seed-tert-h) 96% 74%);
  --mint: hsl(calc(var(--seed-h) - 101) 74% 71%);
  --gold: hsl(calc(var(--seed-h) + 140) 100% 70%);
  --night: hsl(var(--seed-h) 52% 16%);
  --chalk: hsl(var(--seed-h) 50% 98%);
  --skin: #ffb080;
  --skin-shadow: #e77852;
  position: relative;
  isolation: isolate;
  container-type: size;
  overflow: hidden;
  border-radius: var(--md-sys-shape-corner-extra-extra-large);
  background:
    radial-gradient(ellipse at 98% 28%, hsl(var(--seed-h) 100% 68% / .42), transparent 63%),
    radial-gradient(ellipse at 10% 100%, hsl(var(--seed-tert-h) 100% 70% / .52), transparent 59%),
    var(--md-sys-color-primary-container);
  transition: background-color var(--effects);
}
.brand-copy {
  height: 100%;
  padding: min(7cqw, 44px);
  color: var(--md-sys-color-on-primary-container);
  background: radial-gradient(ellipse 65% 49% at 6% 4%, var(--md-sys-color-primary-container) 55%, transparent);
}
.brand-lockup {
  color: inherit;
  font: var(--md-sys-typescale-label-large-emphasized);
  text-transform: uppercase;
  letter-spacing: .14em;
}
h1 {
  font: var(--md-sys-typescale-display-large-emphasized);
  font-size: min(7.8cqw, 50px);
  line-height: 1.2;
  letter-spacing: -.03em;
  margin-top: 24px;
}
h1 span { display: block; color: color-mix(in srgb, var(--md-sys-color-primary) 76%, currentColor) }
.track {
  position: absolute;
  z-index: -1;
  bottom: max(110px - 15cqw, (100cqh - 110cqw) * .36);
  left: 50%;
  transform: translateX(-50%);
  width: min(100%, 92cqh);
  overflow: visible;
}
.sun {
  transform-origin: center;
  transform-box: fill-box;
  animation: drift 5s ease-in-out infinite alternate;
}
@keyframes drift {
  to { translate: 0 -9px; rotate: 10deg }
}
.highlights {
  display: flex;
  gap: 12px;
  list-style: none;
  margin: 0;
  padding: 0;
  position: absolute;
  inset: auto 6% 5%;
}
.highlights li {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  padding-block: 17px;
  font: var(--md-sys-typescale-label-large-emphasized);
  border: 1px solid color-mix(in srgb, var(--chalk) 42%, transparent);
  border-radius: var(--md-sys-shape-corner-large);
  background-color: color-mix(in srgb, var(--md-sys-color-surface-container-lowest) 80%, transparent);
  backdrop-filter: blur(18px);
  box-shadow: 0 6px 22px hsl(var(--seed-h) 46% 25% / .06);
}
.highlights svg { width: 22px; color: var(--md-sys-color-primary) }

.auth-card {
  min-width: 0;
  border-radius: var(--md-sys-shape-corner-extra-large);
  background-color: var(--md-sys-color-surface-container-lowest);
  padding: clamp(28px, 3vw, 44px);
  transition: background-color var(--effects);
  container-type: inline-size;
}
.auth-tools, .appearance, .palette { display: flex; align-items: center }
.auth-tools { justify-content: space-between; flex-wrap: wrap; gap: 8px }
.auth-tools :deep(.connected button) { padding-inline: 21px }
.appearance { gap: 12px }
.palette button {
  cursor: pointer;
  display: grid;
  place-items: center;
  background: transparent;
  padding: 0;
  width: max(36px, calc(var(--control-height) - 4px));
  height: var(--control-height);
  border: none;
  border-radius: 50%;
  transition: transform var(--spatial-fast);
}
.palette button::before, .palette svg {
  grid-area: 1 / 1;
  border-radius: 50%;
}
.palette button::before {
  content: '';
  width: 22px;
  aspect-ratio: 1;
  background-color: hsl(var(--hue) 78% 54%);
  transition: border-radius var(--spatial-fast), outline-color var(--effects-fast);
}
.palette button[aria-pressed=true]::before {
  background-color: var(--md-sys-color-primary);
  outline: 2px solid var(--md-sys-color-primary);
  outline-offset: 2px;
}
.palette svg { width: 16px; color: var(--md-sys-color-on-primary); stroke: currentColor; stroke-width: 50 }
.palette button:hover { transform: scale(1.12) }
.palette button:active { transform: scale(.94) }
.palette button:active::before { border-radius: 6px }
.auth-heading { margin: 28px 0 24px }
.eyebrow { display: flex; align-items: center; gap: 9px }
.eyebrow::before { content: ''; height: 3px; width: 24px; border-radius: 4px; background: currentColor }
h2 { font: var(--md-sys-typescale-headline-medium-emphasized); margin: 6px 0 }
.auth-fields {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px 14px;
  margin-bottom: 24px;
}
.wide { grid-column: 1 / -1 }
.auth-fields .el-form-item { margin: 0 }
.auth-fields :deep(.el-form-item__label) { font: var(--md-sys-typescale-label-large-emphasized) }
.auth-fields :deep(.el-input__wrapper) { min-height: 52px; padding-inline: 16px; border-radius: 16px }
.auth-fields :deep(.el-input__icon) { font-size: 18px }
.auth-fields :deep(.el-form-item__error) { position: static; line-height: 1.5 }
.auth-submit {
  width: 100%;
  min-height: 56px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  border: none;
  border-radius: 28px;
  background-color: var(--md-sys-color-primary);
  color: var(--md-sys-color-on-primary);
  font: var(--md-sys-typescale-title-medium-emphasized);
  transition: transform var(--spatial-fast), border-radius var(--spatial-fast),
    background-color var(--effects-fast), color var(--effects-fast);
}
.auth-submit svg { width: 22px; transition: transform var(--spatial-fast) }
.auth-submit:enabled:hover { background-color: color-mix(in srgb, var(--md-sys-color-primary) 91%, var(--ink)) }
.auth-submit:hover svg { transform: translateX(4px) }
.auth-submit:enabled:active { transform: scale(.96); border-radius: 12px }
.auth-submit:disabled { cursor: progress }
.auth-submit .indicator { color: inherit }

.demo-section { margin-top: 28px; border-top: 1px solid var(--line); padding-top: 22px }
h3 { font: var(--md-sys-typescale-title-small-emphasized) }
.demo-section .split span, .demo-grid small { font: var(--md-sys-typescale-body-small); color: var(--muted) }
.demo-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-top: 14px }
.demo-grid button {
  display: grid;
  gap: 2px;
  justify-items: center;
  cursor: pointer;
  padding: 12px 4px;
  border: none;
  border-radius: var(--md-sys-shape-corner-large);
  color: var(--ink);
  background-color: var(--md-sys-color-surface-container-low);
  font: var(--md-sys-typescale-label-large-emphasized);
  transition: transform var(--spatial-fast), border-radius var(--spatial-fast), background-color var(--effects-fast);
}
.demo-grid .shape-badge { margin-bottom: 4px; transition: transform var(--spatial-fast), fill var(--effects-fast) }
.demo-grid .shape-badge.surface {
  fill: var(--md-sys-color-success-container);
  color: var(--md-sys-color-on-success-container);
}
.demo-grid button:enabled:hover { transform: translateY(-3px); background-color: var(--md-sys-color-surface-container) }
.demo-grid button:enabled:hover .shape-badge { transform: rotate(-10deg) scale(1.1) }
.demo-grid button[aria-pressed=true] {
  background-color: var(--md-sys-color-primary-container);
  box-shadow: inset 0 0 0 2px var(--md-sys-color-primary);
}
.demo-grid button[aria-pressed=true] .shape-badge {
  color: var(--md-sys-color-on-primary);
  fill: var(--md-sys-color-primary);
  transform: scale(1.08);
}
.demo-grid button:enabled:active { transform: scale(.94); border-radius: 12px }
.demo-grid button:disabled { cursor: default; opacity: .6 }

@media (min-width: 921px) and (max-height: 760px) {
  .auth-card { padding-block: 24px }
  .auth-heading { margin: 20px 0 }
}
@container (width < 450px) {
  .platform-mobile .auth-tools { flex-direction: column-reverse; align-items: stretch }
  .platform-mobile .appearance { justify-content: space-between }
  .platform-mobile .auth-tools :deep(.connected button) { flex: 1 }
}
@container (width < 395px) {
  .auth-tools { flex-direction: column-reverse; align-items: stretch; gap: 16px }
  .appearance { justify-content: space-between }
  .auth-tools :deep(.connected button) { flex: 1 }
  .auth-fields { grid-template-columns: minmax(0, 1fr) }
}
@container (width < 300px) {
  .demo-grid { grid-template-columns: repeat(2, minmax(0, 1fr)) }
  .platform-mobile .auth-tools { display: grid; grid-template-columns: 1fr auto; gap: 8px }
  .platform-mobile .appearance { display: contents }
  .platform-mobile .palette { grid-area: 1 / 1 / 2 / -1; justify-content: space-between }
}
@media (max-width: 1100px) {
  .highlights { gap: 6px; inset-inline: 4% }
  .highlights li { gap: 5px; font-size: 13px }
}
@media (max-width: 920px) {
  .auth-layout { max-width: 560px; grid-template-columns: minmax(0, 1fr); gap: 14px }
  .auth-brand { height: 155px; border-radius: 32px }
  .brand-copy {
    padding: 24px;
    background: linear-gradient(90deg, var(--md-sys-color-primary-container) 35%, transparent 62%);
  }
  .brand-lockup { font-size: 11px; gap: 6px }
  .brand-lockup .shape-badge { zoom: .7 }
  h1 { font-size: clamp(20px, 5vw, 26px); margin-top: 10px }
  .track { width: min(49%, 132cqh); left: auto; right: 1%; transform: none; top: 17%; bottom: auto }
  .highlights { display: none }
}
@media (max-width: 520px) {
  .auth-shell { padding: 10px }
  .auth-card { padding: 20px clamp(14px, 5vw, 24px) 24px }
  .auth-brand { height: 116px }
  .brand-copy { padding: 14px 18px }
  .brand-lockup { font-size: 10px }
  h1 { margin-top: 6px }
  .auth-heading { margin: 20px 0 }
  .demo-grid { gap: 6px }
}
.platform-mobile .palette button { width: 48px }
</style>
