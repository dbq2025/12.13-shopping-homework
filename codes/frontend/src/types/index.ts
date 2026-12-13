export type Role = 'USER' | 'ADMIN'
export type Status = 'ENABLED' | 'DISABLED'
export interface Profile { nickname: string; phone: string | null }
export interface User extends Profile { id: string; email: string; role: Role; status: Status }
export interface Session { token: string; expiresAt: string; user: User }
export interface Credentials { email: string; password: string; captchaId: string; captchaCode: string }
export interface Captcha { image: string; captchaId: string; expiresIn: number }
export interface Page<T> { records: T[]; total: number; page: number; size: number }
export interface Filter { page: number; size: number; keyword?: string; status?: Status }
export type UserPatch = Partial<Profile & { status: Status }>
