import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api/auth'
import { officeRoles, roles, type Role } from '@/types/enums'
import type { LoginRequest, UpdateProfileRequest } from '@/types/requests'
import type { UserVO } from '@/types/responses'
import { readToken, saveToken } from '@/utils/request'

export const mobilePaths = {
  MEMBER: 'frontend/mobile/member-h5.html',
  COACH: 'frontend/mobile/coach-h5.html',
} as const

export const useAuthStore = defineStore('auth', () => {
  const token = ref(readToken())
  const user = ref<UserVO>()
  const role = computed(() => user.value?.role)
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isOffice = computed(() => allows(officeRoles))
  let restoreRequest: Promise<void> | undefined

  function allows(roles: readonly Role[]) {
    return role.value != null && roles.includes(role.value)
  }

  // 登录与旧会话恢复共用角色校验，校验通过前不写入用户或新令牌。
  function requireOfficeRole(role: Role) {
    if (officeRoles.includes(role)) return
    clearSession()
    const message = '管理后台仅限管理员与前台使用' + (role === 'MEMBER' || role === 'COACH'
      ? '，' + roles[role] + '请打开移动端 H5（' + mobilePaths[role] + '）' : '')
    ElMessage.warning({ message, grouping: true })
    throw new Error(message)
  }

  async function login(body: LoginRequest) {
    const result = await authApi.login(body)
    requireOfficeRole(result.user.role)
    saveToken(result.token)
    token.value = result.token
    user.value = result.user
  }

  function restore() {
    const currentToken = token.value
    if (!currentToken || user.value) return
    restoreRequest ??= authApi.me().then((profile) => {
      if (token.value !== currentToken) return
      requireOfficeRole(profile.role)
      user.value = profile
    }).finally(() => { restoreRequest = undefined })
    return restoreRequest
  }

  async function updateProfile(body: UpdateProfileRequest) {
    const currentToken = token.value
    const profile = await authApi.profile(body)
    if (currentToken === token.value) user.value = profile
  }

  function clearSession() {
    saveToken(null)
    token.value = null
    user.value = undefined
  }

  // 仅主动退出发送审计请求。401 回调直接清理本地会话，避免循环登出。
  async function signOut() {
    const currentToken = token.value
    try {
      if (currentToken) await authApi.logout()
    } catch {
      // 请求失败已由拦截器提示，仍须完成本地退出。
    } finally {
      if (token.value === currentToken) clearSession()
    }
  }

  return { token, user, role, isAdmin, isOffice, allows, login, restore, updateProfile, clearSession, signOut }
})
