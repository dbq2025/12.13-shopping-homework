import { request } from '../utils/request'
import type { State } from './order'

export interface Question { message:string; topicId?:string }
export type Action = 'LOGIN' | 'CART' | 'ORDERS' | 'GUIDE' | 'ORDER_DETAIL'
export interface Reply {
  answer:string
  intent:'FAQ' | 'CLARIFY' | 'ORDER_REQUIRED' | 'GUIDE' | 'UNSUPPORTED' | 'ORDER_STATUS' | 'ORDER_AMOUNT' | 'ORDER_TIME' | 'ORDER_ACTION'
  order?:{ id:string; status:State; amount:string|null; events:{type:string;time:string}[] }
  topicId:string|null
  evidence:{ id:string; title:string }[]
  suggestions:string[]
  action:Action|null
  mode:'LOCAL'
}

export const ask = (question:Question, signal:AbortSignal) =>
  request<Reply>('POST', '/support/faq', question, signal)

export const askOrder = (id:string, message:string, signal:AbortSignal) =>
  request<Reply>('POST', '/support/orders/'+id+'/ask', {message}, signal)
