<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElButton, ElMessage, ElMessageBox } from 'element-plus'
import { actions, order, processOrder, type Action, type Order } from '../api/order'
import { ApiError, messageOf } from '../utils/request'
import { useSupport } from '../stores/support'
import OrderStatus from './OrderStatus.vue'
import OrderSummary from './OrderSummary.vue'

const support=useSupport()
const route=useRoute(), admin=!!route.meta.admin
const data=ref<Order>(), busy=ref(false), error=ref('')
const available=computed<Action[]>(()=>{
  switch(data.value?.status){
    case 'PENDING_PAYMENT': return admin?['cancel']:['pay','cancel']
    case 'PENDING_SHIPMENT': return admin?['ship']:[]
    case 'SHIPPED': return admin?[]:['receive']
    default: return []
  }
})
const steps=computed(()=>{
  const o=data.value
  if(!o) return []
  const first={label:'提交订单',time:o.createdAt}
  if(o.status==='CANCELLED') return [first,{label:'订单取消',time:o.cancelledAt}]
  return [first,{label:'付款',time:o.paidAt},{label:'发货',time:o.shippedAt},{label:'确认收货',time:o.completedAt}]
})
async function load(){
  const id=String(route.params.id)
  error.value=''
  data.value=undefined
  try{
    const result=await order(admin,id)
    if(id===route.params.id) data.value=result
  }catch(e){if(id===route.params.id) error.value=messageOf(e)}
}
async function run(action:Action){
  if(!data.value || busy.value) return
  const {id,orderNo}=data.value
  busy.value=true
  try{
    const ok=await ElMessageBox.confirm('订单 '+orderNo+'，确定要'+actions[action]+'吗？',actions[action],
      {confirmButtonText:'确定',cancelButtonText:'返回'}).catch(()=>false)
    if(!ok || id!==route.params.id) return
    const result=await processOrder(admin,id,action)
    if(id===route.params.id) data.value=result
    ElMessage.success(actions[action]+'成功')
  }catch(e){
    ElMessage.error(messageOf(e))
    if(e instanceof ApiError && e.code===40904) await load()
  }finally{busy.value=false}
}
watch(()=>route.params.id,load,{immediate:true})
// 管理员可能在咨询期间发货。仍由原详情接口决定按钮与时间线。
watch(()=>support.turns.at(-1)?.reply?.order, facts=>{
  if(!admin && facts && facts.id===data.value?.id && facts.status!==data.value.status) void load()
})
</script>
<template>
<section :class="{shop:!admin}">
  <router-link :to="admin?'/admin/orders':'/orders'">← 返回订单列表</router-link>
  <h1>订单详情 <small v-if="data">订单号 {{data.orderNo}}</small></h1>
  <div class="list">
    <p v-if="error" class="error">{{error}} <ElButton @click="load">重试</ElButton></p>
    <template v-else-if="data">
      <div class="orderhead"><OrderStatus :status="data.status"/> <strong>订单进度</strong>
        <ElButton v-if="!admin" type="primary" plain size="small" :disabled="busy"
          @click="support.consult(data.id,data.orderNo)">咨询这笔订单</ElButton>
      </div>
      <ol class="timeline">
        <li v-for="step in steps" :key="step.label" :class="{done:step.time}">
          {{step.label}}<time>{{step.time?.slice(0,19).replace('T',' ')||'—'}}</time>
        </li>
      </ol>
      <p class="address"><strong>收货信息</strong>　{{data.receiver}}　{{data.phone}}　{{data.address}}</p>
      <OrderSummary :quote="data"/>
      <div class="trade-row end" v-if="available.length">
        <ElButton v-for="action in available" :key="action" :disabled="busy"
          :type="action==='cancel'?'default':'primary'" @click="run(action)">{{actions[action]}}</ElButton>
      </div>
    </template>
    <p v-else>正在加载…</p>
  </div>
</section>
</template>
