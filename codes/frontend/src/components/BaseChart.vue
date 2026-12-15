<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import { init, use, type ECharts, type EChartsCoreOption } from 'echarts/core'
import { BarChart, PieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([BarChart,PieChart,GridComponent,TooltipComponent,CanvasRenderer])
const props=defineProps<{option:EChartsCoreOption}>()
const reduced=window.matchMedia('(prefers-reduced-motion: reduce)').matches
const host=ref<HTMLDivElement>()
let chart:ECharts|undefined
const observer=new ResizeObserver(()=>chart?.resize())
onMounted(()=>{
  chart=init(host.value!)
  chart.setOption({...props.option,animation:!reduced})
  observer.observe(host.value!)
})
watch(()=>props.option,option=>chart?.setOption({...option,animation:!reduced},true))
onBeforeUnmount(()=>{
  observer.disconnect()
  chart?.dispose()
})
</script>
<template><div ref="host" style="height:350px;width:100%"></div></template>
