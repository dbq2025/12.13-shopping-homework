<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import StatisticsPanel from '../../components/StatisticsPanel.vue'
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
const colors=['#245bd6','#08847e','#ec9841','#7965cc','#cc5571','#56a7dd','#60778c']
const ranked=computed(()=>[...rows.value].sort((a,b)=>b.orderCount-a.orderCount))
const option=computed(()=>({
  color:colors,
  tooltip:{renderMode:'richText',confine:true,formatter:'{b}  {c} 单'},
  series:[{type:'pie',radius:['54%','80%'],label:{show:false},
    itemStyle:{borderWidth:3,borderColor:'#fff',borderRadius:5},
    data:ranked.value.map(r=>({name:r.categoryName,value:r.orderCount}))}],
}))
</script>
<template>
  <StatisticsPanel v-model="year" title="分类成交订单" note="按支付年份统计。同一订单在每类中只计一次，占比按各类订单数之和计算。"
    :busy="busy" :error="error" :empty="!rows.length" @retry="load">
    <div class="breakdown">
      <div class="ring">
        <BaseChart :option="option" aria-hidden="true"/>
        <span><strong>{{rows.length}}</strong>成交分类</span>
      </div>
      <div>
        <div class="entry"><span>商品分类</span><span>成交订单</span><span>占比</span></div>
        <div v-for="(row,i) in ranked" :key="row.categoryId" class="entry">
          <strong><i :style="{background:colors[i%colors.length]}"/>{{row.categoryName}}</strong>
          <span>{{row.orderCount}} 单</span><b>{{percent(row.ratio)}}</b>
        </div>
      </div>
    </div>
  </StatisticsPanel>
</template>
<style scoped>
.breakdown { display:grid; grid-template-columns:44% 1fr; align-items:center; padding:24px 4% 28px 0; gap:4% }
.ring { position:relative; min-width:0 }
.ring span { position:absolute; inset:50% auto auto 50%; transform:translate(-50%,-50%); text-align:center; color:var(--muted); pointer-events:none }
.ring strong { display:block; font-size:38px; line-height:1.2; color:var(--ink) }
.entry { display:grid; grid-template-columns:1fr 27% 26%; text-align:right; padding:16px 0; font-variant-numeric:tabular-nums }
.entry:first-child { color:var(--muted); font-size:14px }
.entry+.entry { border-top:1px solid var(--rule) }
.entry :first-child { text-align:left; overflow-wrap:anywhere }
.entry i { display:inline-block; width:11px; height:11px; margin-right:9px; border-radius:3px }
.entry b { color:var(--blue) }
@media(max-width:940px){.breakdown { display:block; padding:0 0 16px }.ring > div { height:255px!important }}
</style>
