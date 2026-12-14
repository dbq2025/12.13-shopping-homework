<script setup lang="ts">
import ProductImage from '../../components/ProductImage.vue'
import { computed, onMounted, ref } from 'vue'
import { ElButton, ElCheckbox, ElInputNumber, ElMessageBox } from 'element-plus'
import { changeItem, clearCart, removeItem, selectItems } from '../../api/cart'
import { useCart } from '../../stores/cart'
import { messageOf } from '../../utils/request'

const cart=useCart()
const busy=ref(false), error=ref('')
const selected=computed(()=>cart.items.filter(row=>row.selected))
const all=computed(()=>cart.items.length>0 && selected.value.length===cart.items.length)
const ready=computed(()=>selected.value.length>0 && selected.value.every(item=>item.available))
// 用整数分计算展示金额，结算时仍以服务端报价为准。
const total=computed(()=>{
  const cents=selected.value.reduce((sum,row)=>sum+BigInt(row.price.replace('.',''))*BigInt(row.quantity),0n)
  return String(cents/100n)+'.'+String(cents%100n).padStart(2,'0')
})
async function update(task?:()=>Promise<unknown>){
  if(busy.value) return
  busy.value=true
  error.value=''
  try{
    if(task) await task()
    await cart.refresh()
  }catch(e){error.value=messageOf(e)}
  finally{busy.value=false}
}
function toggleAll(){
  const ids=cart.items.map(row=>row.id)
  return update(()=>selectItems(ids,!all.value))
}
async function empty(){
  if(await ElMessageBox.confirm('将移除购物车中的所有商品，确定清空？','清空购物车').catch(()=>false))
    await update(clearCart)
}
onMounted(()=>update())
</script>
<template>
<section class="shop">
  <h1>购物车 <small>{{cart.items.length}} 项商品</small></h1>
  <div class="split">
    <p v-if="error" class="error">{{error}} <ElButton @click="update()">重新加载</ElButton></p>
    <template v-else-if="cart.items.length">
      <div class="list basket">
        <div class="trade-row">
          <ElCheckbox :model-value="all" :indeterminate="!!selected.length&&!all" :disabled="busy" @change="toggleAll">全选</ElCheckbox>
          <ElButton text :disabled="busy" @click="empty">清空购物车</ElButton>
        </div>
        <div class="trade-row" v-for="row in cart.items" :key="row.id">
          <ElCheckbox :aria-label="'选择'+row.name" :model-value="row.selected" :disabled="busy"
            @change="update(()=>changeItem(row.id,{selected:!row.selected}))"/>
          <ProductImage :cover="row.cover" :color="row.color" class="mini" alt=""/>
          <div class="grow"><router-link v-if="row.available" :to="'/products/'+row.productId">{{row.name}}</router-link><strong v-else>{{row.name}}</strong><br>{{row.color}} · {{row.model}}
            <span class="error" v-if="!row.available"> 库存不足或已失效</span>
          </div>
          <b>¥ {{row.price}}</b>
          <ElInputNumber aria-label="数量" size="small" :model-value="row.quantity" :disabled="busy||!row.stock"
            :min="1" :value-on-clear="row.quantity" step-strictly
            @change="n=>n && update(()=>changeItem(row.id,{quantity:n}))"/>
          <ElButton text :disabled="busy" @click="update(()=>removeItem(row.id))">删除</ElButton>
        </div>
      </div>
      <aside class="list summary">
        <h2>结算明细</h2>
        <span v-if="selected.length&&!ready" class="error">请调整数量或取消勾选不可购买项</span>
        <p>已选商品 <b>{{selected.reduce((n,item)=>n+item.quantity,0)}} 件</b></p>
        <div class="due">合计 <strong>¥ {{total}}</strong></div>
        <ElButton type="primary" :disabled="busy||!ready"
          @click="$router.push({path:'/checkout',query:{cartItemIds:selected.map(row=>row.id)}})">去结算</ElButton>
        <router-link to="/products">继续选购</router-link>
      </aside>
    </template>
    <p v-else-if="busy">正在加载…</p>
    <p v-else class="list blank">购物车还是空的　<router-link to="/products">去选购</router-link></p>
  </div>
</section>
</template>
