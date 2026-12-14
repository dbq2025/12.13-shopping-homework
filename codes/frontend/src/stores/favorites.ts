import {defineStore} from 'pinia'
import {ref,watch} from 'vue'
import {useAuth} from './auth'
import {request} from '../utils/request'
export const useFavorites=defineStore('favorites',()=>{
  const auth=useAuth()
  const flags=ref<Record<string,boolean>>({})
  watch(()=>auth.token,()=>{flags.value={}},{flush:'sync'})
  async function sync(id:string,method:'GET'|'PUT'|'DELETE'){
    const token=auth.token
    const result=await request<{favorited:boolean}>(method,'/favorites/'+id)
    if(token===auth.token) flags.value[id]=result.favorited
  }
  return {flags,sync}
})
