import { request } from '../utils/request'
import type { Profile, User } from '../types'

export const me = () => request<User>('GET', '/users/me')
export const saveProfile = (body: Profile) => request<User>('PUT', '/users/me', body)
