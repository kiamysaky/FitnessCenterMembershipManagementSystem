import { get, post, put } from '@/utils/request'
import type { ChangePasswordRequest, LoginRequest, UpdateProfileRequest } from '@/types/requests'
import type { LoginVO, UserVO } from '@/types/responses'

export const authApi = {
  login: (body: LoginRequest) => post<LoginVO>('/auth/login', body),
  logout: () => post<null>('/auth/logout'),
  me: () => get<UserVO>('/auth/me'),
  profile: (body: UpdateProfileRequest) => put<UserVO>('/auth/profile', body),
  password: (body: ChangePasswordRequest) => put<null>('/auth/password', body),
}
