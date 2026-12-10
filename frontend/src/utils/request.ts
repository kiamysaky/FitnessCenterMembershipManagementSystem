import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResult } from '@/types/responses'

const TOKEN_KEY = 'fitness-center-token'
export const readToken = () => sessionStorage.getItem(TOKEN_KEY)
export function saveToken(token: string | null) {
  if (token) sessionStorage.setItem(TOKEN_KEY, token)
  else sessionStorage.removeItem(TOKEN_KEY)
}

const client = axios.create({ baseURL: '/api/v1', timeout: 20000 })
let handleExpiredSession = () => {}

export function onSessionExpired(handler: () => void) {
  handleExpiredSession = handler
}

const publicPaths = new Set(['/auth/login', '/auth/register'])

client.interceptors.request.use((config) => {
  const token = readToken()
  if (token && !publicPaths.has(config.url ?? '')) config.headers.set('Authorization', 'Bearer ' + token)
  return config
})

function reportError(code: number | undefined, message: string | undefined, config?: AxiosRequestConfig) {
  if (code === 401 && !publicPaths.has(config?.url ?? '')) {
    if (config?.headers?.Authorization !== 'Bearer ' + readToken()) return
    handleExpiredSession()
    ElMessage.warning({ message: '登录已失效，请重新登录', grouping: true })
    return
  }
  ElMessage.error({
    message: message || (code === 403 ? '当前账号没有操作权限' : '请求失败，请稍后重试'),
    grouping: true,
  })
}

client.interceptors.response.use(async (response) => {
  if (response.data instanceof Blob) return response
  const result = response.data as ApiResult<unknown>
  if (result?.code === 200) return response
  reportError(result?.code, result?.message, response.config)
  throw new Error(result?.message || '服务响应异常')
}, async (error: AxiosError<ApiResult<unknown> | Blob>) => {
  const data = error.response?.data
  let result: ApiResult<unknown> | undefined
  if (data instanceof Blob) {
    try { result = JSON.parse(await data.text()) } catch { /* 附件响应可能不包含 JSON。 */ }
  } else {
    result = data
  }
  reportError(result?.code ?? error.response?.status, result?.message, error.config)
  throw error
})

export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await client.request<ApiResult<T>>(config)
  return response.data.data
}

export const get = <T>(url: string, params?: object) => request<T>({ url, params })
export const post = <T>(url: string, data?: object) => request<T>({ url, method: 'POST', data })
export const put = <T>(url: string, data: object) => request<T>({ url, method: 'PUT', data })
export const patch = <T>(url: string, data?: object) => request<T>({ url, method: 'PATCH', data })
export const remove = (url: string) => request<null>({ url, method: 'DELETE' })

export async function download(url: string, fallback: string, params?: object) {
  const response = await client.get<Blob>(url, { params, responseType: 'blob' })
  const disposition = String(response.headers['content-disposition'] ?? '')
  const filename = disposition.match(/filename="([^"]+)"/i)?.[1] ?? disposition.match(/filename=([^;]+)/i)?.[1] ?? fallback
  const objectUrl = URL.createObjectURL(response.data)
  const anchor = document.createElement('a')
  anchor.href = objectUrl
  anchor.download = filename
  document.body.append(anchor)
  anchor.click()
  anchor.remove()
  window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000)
}
