import { request } from '../utils/request'

export interface Reference { productId:string; skuId:string }
interface Filters {
  categoryId:string|null; keyword:string|null; minPrice:string|null; maxPrice:string|null
  color:string|null; model:string|null
}
export interface Context extends Filters { references:Reference[]; focus:Reference|null }
export interface AssistantProduct {
  id:string; name:string; cover:string; categoryId:string; categoryName:string
  skuId:string; color:string; model:string; price:string; stock:number
}
export interface Question {
  message:string; context?:Context; currentProductId?:string; currentSkuId?:string
}
export interface Reply {
  answer:string; mode:'LOCAL'|'MODEL'; intent:string; products:AssistantProduct[]; context:Context
}
export const ask = (body:Question) => request<Reply>('POST','/assistant/chat',body)
