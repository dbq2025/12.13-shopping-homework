import { request } from '../utils/request'
import type { Filter, Page, User, UserPatch } from '../types'

export const users = (params: Filter) => request<Page<User>>('GET', '/admin/users', params)
export const editUser = (id: string, body: UserPatch) =>
  request<User>('PATCH', '/admin/users/' + id, body)
