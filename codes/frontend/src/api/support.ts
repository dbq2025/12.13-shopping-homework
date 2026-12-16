import { request } from '../utils/request'

export interface Question { message:string; topicId?:string }
export type Action = 'LOGIN' | 'CART' | 'ORDERS' | 'GUIDE'
export interface Reply {
  answer:string
  intent:'FAQ' | 'CLARIFY' | 'ORDER_REQUIRED' | 'GUIDE' | 'UNSUPPORTED'
  topicId:string|null
  evidence:{ id:string; title:string }[]
  suggestions:string[]
  action:Action|null
  mode:'LOCAL'
}

export const ask = (question:Question, signal:AbortSignal) =>
  request<Reply>('POST', '/support/faq', question, signal)
