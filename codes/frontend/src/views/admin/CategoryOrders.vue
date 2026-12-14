<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElButton, ElDatePicker } from 'element-plus'
import { categoryOrders, type CategoryOrders } from '../../api/statistics'
import { messageOf } from '../../utils/request'
import BaseChart from '../../components/BaseChart.vue'

const year=ref(new Date().getFullYear().toString())
const rows=ref<CategoryOrders[]>([]), busy=ref(false), error=ref('')
async function load(){
  const target=year.value
  busy.value=true
  error.value=''
  try{
    const result=await categoryOrders(Number(target))
    if(year.value===target) rows.value=result
  }catch(e){if(year.value===target) error.value=messageOf(e)}
  finally{if(year.value===target) busy.value=false}
}
watch(year,load,{immediate:true})
const percent=(ratio:number)=>(ratio*100).toFixed(2)+'%'
const option=computed(()=>({
  tooltip:{renderMode:'richText',formatter:'{b}  {c} 单'},
  series:[{type:'pie',radius:['46%','74%'],label:{show:false},
    data:rows.value.map(r=>({name:r.categoryName,value:r.orderCount}))}],
}))
</script>
<template>
<section>
  <h1>分类成交订单</h1>
  <div class="list">
    <div class="filters">
      <ElDatePicker v-model="year" type="year" value-format="YYYY" :editable="false" :clearable="false" aria-label="统计年份"/>
      <span class="trade-note">同一订单在每类中只计一次，占比按各类订单数之和计算</span>
    </div>
    <p v-if="busy">正在加载…</p>
    <p v-else-if="error" class="error">{{error}} <ElButton @click="load">重试</ElButton></p>
    <p v-else-if="!rows.length">{{year}} 年暂无成交</p>
    <template v-else>
      <BaseChart :option="option"/>
      <div v-for="row in rows" :key="row.categoryId" class="trade-row">
        <strong class="grow">{{row.categoryName}}</strong>{{row.orderCount}} 单　{{percent(row.ratio)}}
      </div>
    </template>
  </div>
</section>
</template>
