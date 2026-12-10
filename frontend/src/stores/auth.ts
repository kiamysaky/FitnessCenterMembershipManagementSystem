import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/api/auth'
import { officeRoles, type Role } from '@/types/enums'
import type { LoginRequest, UpdateProfileRequest } from '@/types/requests'
import type { UserVO } from '@/types/responses'
import { readToken, saveToken } from '@/utils/request'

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

  async function login(body: LoginRequest) {
    const result = await authApi.login(body)
    saveToken(result.token)
    token.value = result.token
    user.value = result.user
  }

  function restore() {
    const currentToken = token.value
    if (!currentToken || user.value) return
    restoreRequest ??= authApi.me().then((profile) => {
      if (token.value === currentToken) user.value = profile
    }).finally(() => { restoreRequest = undefined })
    return restoreRequest
  }

  async function updateProfile(body: UpdateProfileRequest) {
    const currentToken = token.value
    const profile = await authApi.profile(body)
    if (currentToken === token.value) user.value = profile
  }

  function logout() {
    saveToken(null)
    token.value = null
    user.value = undefined
  }

  return { token, user, role, isAdmin, isOffice, allows, login, restore, updateProfile, logout }
})
