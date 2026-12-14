<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElButton, ElDatePicker } from 'element-plus'
import { monthlySales, type Sales } from '../../api/statistics'
import { messageOf } from '../../utils/request'
import BaseChart from '../../components/BaseChart.vue'

const year=ref(new Date().getFullYear().toString())
const rows=ref<Sales[]>([]), busy=ref(false), error=ref('')
async function load(){
  const target=year.value
  busy.value=true
  error.value=''
  try{
    const result=await monthlySales(Number(target))
    if(year.value===target) rows.value=result
  }catch(e){if(year.value===target) error.value=messageOf(e)}
  finally{if(year.value===target) busy.value=false}
}
watch(year,load,{immediate:true})
const option=computed(()=>({
  tooltip:{trigger:'axis',renderMode:'richText'},
  grid:{left:50,right:20,bottom:38},
  xAxis:{type:'category',data:rows.value.map(r=>r.month+'月')},
  yAxis:{type:'value',name:'件',minInterval:1},
  series:[{type:'bar',data:rows.value.map(r=>r.quantity),barMaxWidth:44,itemStyle:{color:'#205de2',borderRadius:[6,6,0,0]}}],
}))
</script>
<template>
<section>
  <h1>月销量</h1>
  <div class="list">
    <div class="filters">
      <ElDatePicker v-model="year" type="year" value-format="YYYY" :editable="false" :clearable="false" aria-label="统计年份"/>
      <span class="trade-note">按北京时间的支付月份统计商品件数</span>
    </div>
    <p v-if="busy">正在加载…</p>
    <p v-else-if="error" class="error">{{error}} <ElButton @click="load">重试</ElButton></p>
    <p v-else-if="!rows.some(row=>row.quantity)">{{year}} 年暂无成交</p>
    <template v-else>
      <BaseChart :option="option"/>
      <p>全年销量 <strong>{{rows.reduce((sum,row)=>sum+row.quantity,0)}} 件</strong></p>
    </template>
  </div>
</section>
</template>
