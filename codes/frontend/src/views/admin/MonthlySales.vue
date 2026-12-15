<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import StatisticsPanel from '../../components/StatisticsPanel.vue'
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
const total=computed(()=>rows.value.reduce((sum,row)=>sum+row.quantity,0))
const peak=computed(()=>Math.max(...rows.value.map(row=>row.quantity)))
const option=computed(()=>({
  tooltip:{trigger:'axis',renderMode:'richText',confine:true,formatter:'{b}  {c} 件',axisPointer:{type:'shadow',shadowStyle:{color:'#f0f5ff'}}},
  grid:{left:36,right:14,top:34,bottom:48},
  xAxis:{type:'category',data:rows.value.map(r=>r.month+'月'),axisTick:{show:false},axisLine:{lineStyle:{color:'#d8e2ef'}},axisLabel:{color:'#526783'}},
  yAxis:{type:'value',minInterval:1,splitLine:{lineStyle:{type:'dashed',color:'#e0e8f2'}}},
  series:[{type:'bar',barMaxWidth:48,itemStyle:{color:'#245bd6',borderRadius:[6,6,0,0]},
    label:{show:true,position:'top',color:'#354a6b'},
    data:rows.value.map(r=>r.quantity)}],
}))
</script>
<template>
  <StatisticsPanel v-model="year" title="月销量" note="按北京时间的支付月份统计，包含待发货、待收货和已完成订单。"
    :busy="busy" :error="error" :empty="!total" @retry="load">
    <div class="metrics">
      <div>全年销量<strong>{{total}} 件</strong></div>
      <div>单月最高<strong>{{peak}} 件</strong></div>
      <div>有成交月份<strong>{{rows.filter(r=>r.quantity).length}} 个月</strong></div>
    </div>
    <BaseChart :option="option" role="img" :aria-label="rows.map(r=>r.month+'月 '+r.quantity+'件').join('，')"/>
  </StatisticsPanel>
</template>
