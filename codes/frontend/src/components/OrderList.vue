<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElButton, ElInput, ElPagination, ElSelect, ElOption, ElTable, ElTableColumn } from 'element-plus'
import { orders, states, type State, type Summary } from '../api/order'
import { messageOf } from '../utils/request'
import OrderStatus from './OrderStatus.vue'

const admin=!!useRoute().meta.admin
const rows=ref<Summary[]>([]), status=ref<State>(), orderNo=ref('')
const page=ref(1), total=ref(0), busy=ref(false), error=ref('')
async function load(n=1){
  if(busy.value) return
  busy.value=true
  error.value=''
  try{
    const result=await orders(admin,{page:n,size:20,status:status.value||undefined,
      orderNo:admin && orderNo.value.trim() || undefined})
    rows.value=result.records
    page.value=result.page
    total.value=result.total
  }catch(e){error.value=messageOf(e)}
  finally{busy.value=false}
}
onMounted(()=>load())
</script>
<template>
<section :class="{shop:!admin}">
  <h1>{{admin?'订单管理':'我的订单'}} <small>共 {{total}} 笔</small></h1>
  <div class="list">
    <div class="filters">
      <ElInput v-if="admin" v-model="orderNo" placeholder="完整订单号" clearable @keyup.enter="load()"/>
      <ElSelect v-if="admin" v-model="status" clearable placeholder="全部状态">
        <ElOption v-for="(label,value) in states" :key="value" :label="label" :value="value"/>
      </ElSelect>
      <div class="tabs" v-else>
        <button :aria-pressed="!status" :disabled="busy" @click="status=undefined;load()">全部订单</button>
        <button v-for="(label,value) in states" :key="value" :aria-pressed="status===value" :disabled="busy" @click="status=value;load()">{{label}}</button>
      </div>
      <ElButton v-if="admin" type="primary" :loading="busy" @click="load()">查询</ElButton>
    </div>
    <p v-if="error" class="error">{{error}} <ElButton @click="load()">重试</ElButton></p>
    <template v-else>
      <ElTable :data="rows" :empty-text="busy?'正在加载…':'暂无订单'">
        <ElTableColumn prop="orderNo" label="订单号" min-width="210"/>
        <ElTableColumn label="下单时间" min-width="180"><template #default="{row}">{{row.createdAt.slice(0,19).replace('T',' ')}}</template></ElTableColumn>
        <ElTableColumn label="订单金额" min-width="120"><template #default="{row}">¥ {{row.amount}}</template></ElTableColumn>
        <ElTableColumn label="状态" width="100"><template #default="{row}"><OrderStatus :status="row.status"/></template></ElTableColumn>
        <ElTableColumn label="操作" fixed="right" width="95"><template #default="{row}">
          <router-link :to="(admin?'/admin':'')+'/orders/'+row.id">查看详情</router-link>
        </template></ElTableColumn>
      </ElTable>
      <ElPagination layout="prev, pager, next" :total="total" :page-size="20" :current-page="page" :disabled="busy" @current-change="load"/>
    </template>
  </div>
</section>
</template>
