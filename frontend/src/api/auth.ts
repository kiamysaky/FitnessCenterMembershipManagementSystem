import { get, post, put } from '@/utils/request'
import type { ChangePasswordRequest, LoginRequest, RegisterRequest, UpdateProfileRequest } from '@/types/requests'
import type { LoginVO, UserVO } from '@/types/responses'

export const authApi = {
  login: (body: LoginRequest) => post<LoginVO>('/auth/login', body),
  register: (body: RegisterRequest) => post<UserVO>('/auth/register', body),
  me: () => get<UserVO>('/auth/me'),
  profile: (body: UpdateProfileRequest) => put<UserVO>('/auth/profile', body),
  password: (body: ChangePasswordRequest) => put<null>('/auth/password', body),
}
