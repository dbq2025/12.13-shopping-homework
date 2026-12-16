import axios from 'axios'
import { useAuth } from '../stores/auth'

const http = axios.create({ baseURL: '/api', timeout: 10000 })
export class ApiError extends Error {
  constructor(message: string, public status: number, public code: number) { super(message) }
}
export const messageOf = (error: unknown) =>
  error instanceof ApiError ? error.message : '暂时无法连接服务，请稍后重试'

http.interceptors.request.use(config => {
  if (config.method === 'post' && config.url === '/support/faq') return config
  if (config.url === '/assistant/chat') {
    config.timeout = 18000
    return config
  }
  const token = useAuth().token
  if (token && (!config.url?.includes('/auth/') || config.url === '/auth/logout')) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

export async function request<T>(method: string, url: string, body?: object, signal?: AbortSignal): Promise<T> {
  const res = await http.request<{ code: number; message: string; data: T }>({
    method, url, signal, ...(method === 'GET' ? { params: body } : { data: body }),
    validateStatus: () => true,
  })
  if (res.status === 200 && res.data?.code === 0) return res.data.data
  const { code, message } = res.data || {}
  // 只撤销发出请求时的会话，避免旧请求清掉新登录。
  const auth = useAuth()
  if ((res.status === 401 || code === 40302) && auth.token &&
      res.config.headers.Authorization === 'Bearer ' + auth.token) auth.clear()
  throw new ApiError(message || '服务异常，请稍后重试', res.status, code)
}
