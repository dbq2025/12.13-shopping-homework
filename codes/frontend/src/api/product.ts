import { request } from '../utils/request'
import type { Page } from '../types'

export interface Category { id:string; name:string; sort:number }
export type Sale = 'ON_SALE' | 'OFF_SALE'
export interface Sku { id?:string; color:string; model:string; stock:number; price:string }
export interface Card {
  id:string; categoryId:string; categoryName:string; name:string; cover:string
  recommended:boolean; status:Sale; minPrice:string
}
export interface Product extends Omit<Card,'id'|'categoryName'|'minPrice'> {
  description:string; images:string[]; skus:Sku[]
}
export type Detail = Card & Product
export const categories = () => request<Category[]>('GET','/categories')
export const home = () => request<{banners:Card[];products:Card[]}>('GET','/home')
export const product = (id:string, admin=false) => request<Detail>('GET',(admin?'/admin':'')+'/products/'+id)
export const products = (params:object,admin=false) => request<Page<Card>>('GET',admin?'/admin/products':'/products',params)
export const pricePattern = /^\d+(\.\d{1,2})?$/
export function money(value:string) {
  const [whole,fraction=''] = value.split('.')
  return whole+'.'+fraction.padEnd(2,'0')
}
