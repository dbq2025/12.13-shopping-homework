import { request } from '../utils/request'

export interface Reference { productId:string; skuId:string }
export const attrs = { ANC:'主动降噪', BLUETOOTH:'蓝牙', SILENT:'静音', BATTERY_LIFE:'续航', REFRESH_RATE:'刷新率' }
export const scenes = { STUDY:'学习', GAME:'游戏', OFFICE:'办公', COMMUTE:'通勤' }
interface Filters {
  attributes:(keyof typeof attrs)[]; scenario:keyof typeof scenes|null; sort:'CHEAP'|'EXPENSIVE'|'RECOMMENDED'
  categoryId:string|null; keyword:string|null; minPrice:string|null; maxPrice:string|null
  color:string|null; model:string|null
}
export interface Context extends Filters { references:Reference[]; focus:Reference|null }
export interface AssistantProduct {
  id:string; name:string; cover:string; categoryId:string; categoryName:string
  skuId:string; color:string; model:string; price:string; stock:number; reasons:string[]
}
export interface Question {
  compareReferences?:Reference[]; message:string; context?:Context; currentProductId?:string; currentSkuId?:string
}
export interface Reply {
  answerMode:'TEMPLATE'|'MODEL'; comparison:{ difference:string; rows:string[][] }|null; suggestions:string[]
  answer:string; mode:'LOCAL'|'MODEL'; intent:string; products:AssistantProduct[]; context:Context
}
export const ask = (body:Question,signal:AbortSignal) => request<Reply>('POST','/assistant/chat',body,signal)
