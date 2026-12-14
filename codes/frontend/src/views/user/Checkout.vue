<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElButton, ElForm, ElFormItem, ElInput, ElMessage } from 'element-plus'
import { preview, submit, type Quote, type Selection, type Submit } from '../../api/order'
import { ApiError, messageOf } from '../../utils/request'
import OrderSummary from '../../components/OrderSummary.vue'

const route=useRoute(), router=useRouter()
function selectionFromQuery():Selection|undefined{
  const {skuId,quantity,cartItemIds}=route.query
  const valid=(v:unknown):v is string=>typeof v==='string' && /^[1-9]\d*$/.test(v)
  if(cartItemIds===undefined && valid(skuId) && valid(quantity) && Number.isSafeInteger(+quantity))
    return {source:'DIRECT',skuId,quantity:+quantity}
  const ids=Array.isArray(cartItemIds)?cartItemIds:[cartItemIds]
  if(skuId===undefined && quantity===undefined && ids.length && ids.every(valid) && new Set(ids).size===ids.length)
    return {source:'CART',cartItemIds:ids}
}
const selection=selectionFromQuery()
const shipping=reactive({receiver:'',phone:'',address:''})
const labels={receiver:'收货人',phone:'联系电话',address:'收货地址'}
const quote=ref<Quote>(), busy=ref(false), error=ref(''), notice=ref('')
const retry=ref<Submit>()
let requestId=''
async function load(){
  if(!selection || busy.value) return
  busy.value=true
  quote.value=undefined
  error.value=''
  try{
    quote.value=await preview(selection)
    requestId=crypto.randomUUID()
  }catch(e){error.value=messageOf(e)}
  finally{busy.value=false}
}
async function place(){
  if(!selection || !quote.value || busy.value) return
  if(!Object.values(shipping).every(v=>v.trim())){
    ElMessage.warning('请完整填写收货信息')
    return
  }
  const body:Submit=retry.value ?? {
    ...selection,...shipping,requestId,
    expectedItems:quote.value.items.map(({skuId,quantity,unitPrice})=>({skuId,quantity,unitPrice})),
  }
  busy.value=true
  notice.value=''
  try{
    const result=await submit(body)
    retry.value=undefined
    await router.replace('/orders/'+result.id)
  }catch(e){
    // 仅结果未知时保留原始提交快照，避免超时后重复创建订单。
    if(!(e instanceof ApiError) || e.status>=500 || e.status===408 || !e.code){
      retry.value=body
      notice.value='提交结果未知，请先查看我的订单或重试原请求，勿重新下单。'
      return
    }
    retry.value=undefined
    requestId=crypto.randomUUID()
    notice.value=messageOf(e)
    if(e.code===40905){
      notice.value='结算内容发生变化，请核对最新报价后再提交。'
      busy.value=false
      await load()
    }else if([40902,40903,40401].includes(e.code)){
      quote.value=undefined
      error.value='请返回调整商品或数量。'
    }
  }finally{busy.value=false}
}
onMounted(load)
</script>
<template>
<section class="shop">
  <h1>确认订单</h1>
  <div class="split">
    <p class="wide error" v-if="notice" role="alert">{{notice}}</p>
    <p v-if="!selection">结算信息无效，请重新选择商品。</p>
    <p v-else-if="error">{{error}} <ElButton @click="load">重新预览</ElButton></p>
    <template v-else-if="quote">
      <div class="list shipping">
        <h2>收货信息</h2>
        <ElForm size="large" label-position="top" :disabled="busy||!!retry" @submit.prevent>
          <ElFormItem v-for="(label,key) in labels" :key="key" required :label="label">
            <ElInput v-model.trim="shipping[key]" :placeholder="'请输入'+label" :type="key==='address'?'textarea':'text'"/>
          </ElFormItem>
        </ElForm>
      </div>
      <aside class="list summary">
        <h2>订单明细</h2>
        <OrderSummary :quote="quote"/>
        <ElButton type="primary" :loading="busy" @click="place">{{retry?'重试原请求':'提交订单'}}</ElButton>
      </aside>
    </template>
    <p v-else>正在重新核价…</p>
    <p class="wide" v-if="!busy&&!retry"><router-link :to="selection?.source==='CART'?'/cart':'/products'">返回选购</router-link></p>
  </div>
</section>
</template>
