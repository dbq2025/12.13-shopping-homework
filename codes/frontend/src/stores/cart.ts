import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import { useAuth } from './auth'
import { cartItems, type CartItem } from '../api/cart'

export const useCart = defineStore('cart',()=>{
  const auth = useAuth()
  const items = ref<CartItem[]>([])
  watch(()=>auth.token,()=>{items.value=[]},{flush:'sync'})
  async function refresh(){
    const token=auth.token
    const rows=await cartItems()
    if(token===auth.token) items.value=rows
  }
  return {items,refresh}
})
