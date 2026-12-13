import { request } from '../utils/request'
import type { Captcha, Credentials, Session, User } from '../types'

export const captcha = () => request<Captcha>('GET', '/auth/captcha')
export const register = (body: Credentials) => request<User>('POST', '/auth/register', body)
export const login = (body: Credentials, admin: boolean) =>
  request<Session>('POST', admin ? '/admin/auth/login' : '/auth/login', body)
export const logout = () => request<null>('POST', '/auth/logout')
