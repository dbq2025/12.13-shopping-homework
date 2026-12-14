import { request } from '../utils/request'
import type { Page } from '../types'

export type Selection = {source:'DIRECT';skuId:string;quantity:number} | {source:'CART';cartItemIds:string[]}
export interface Shipping { receiver:string; phone:string; address:string }
interface Expected { skuId:string; quantity:number; unitPrice:string }
interface Line extends Expected {
  productName:string; categoryId:string; categoryName:string
  color:string; model:string; subtotal:string
}
export interface Quote { items:Line[]; amount:string }
export type Submit = Selection & Shipping & {requestId:string;expectedItems:Expected[]}
export const states = {
  PENDING_PAYMENT:'待付款', PENDING_SHIPMENT:'待发货', SHIPPED:'待收货',
  COMPLETED:'已完成', CANCELLED:'已取消',
}
export type State = keyof typeof states
export interface Summary {
  id:string; orderNo:string; userId:string; status:State; amount:string; createdAt:string
}
export interface Order extends Summary, Shipping {
  items:Line[]; paidAt:string|null; shippedAt:string|null; completedAt:string|null; cancelledAt:string|null
}
export const preview = (selection:Selection) => request<Quote>('POST','/orders/preview',selection)
export const submit = (body:Submit) => request<Order>('POST','/orders',body)
const path = (admin:boolean) => admin ? '/admin/orders' : '/orders'
export const orders = (admin:boolean,params:{page:number;size:number;status?:State;orderNo?:string}) =>
  request<Page<Summary>>('GET',path(admin),params)
export const order = (admin:boolean,id:string) => request<Order>('GET',path(admin)+'/'+id)
export const actions = {pay:'模拟支付',cancel:'取消订单',ship:'确认发货',receive:'确认收货'}
export type Action = keyof typeof actions
export const processOrder = (admin:boolean,id:string,action:Action) =>
  request<Order>('POST',path(admin)+'/'+id+'/'+action)
