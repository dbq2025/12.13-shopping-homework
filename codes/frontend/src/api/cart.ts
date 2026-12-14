import { request } from '../utils/request'

export interface CartItem {
  id:string; productId:string; skuId:string; name:string; cover:string
  color:string; model:string; price:string; stock:number; quantity:number
  selected:boolean; available:boolean
}
type Change = { quantity:number } | { selected:boolean }
const path = '/cart/items'
export const cartItems = () => request<CartItem[]>('GET',path)
export const addItem = (skuId:string,quantity:number) => request<CartItem>('POST',path,{skuId,quantity})
export const changeItem = (id:string,change:Change) => request<CartItem>('PATCH',path+'/'+id,change)
export const selectItems = (ids:string[],selected:boolean) =>
  request<CartItem[]>('PATCH',path,{items:ids.map(id=>({id,selected}))})
export const removeItem = (id:string) => request<null>('DELETE',path+'/'+id)
export const clearCart = () => request<null>('DELETE',path+'?confirm=true')
