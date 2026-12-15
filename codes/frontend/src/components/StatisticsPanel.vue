<script setup lang="ts">
import { ElButton, ElDatePicker } from 'element-plus'

defineProps<{ title:string; note:string; busy:boolean; error:string; empty:boolean }>()
defineEmits<{ retry:[] }>()
const year=defineModel<string>({required:true})
</script>
<template>
  <section class="report">
    <div class="report-title">
      <h1>{{title}}</h1>
      <ElDatePicker v-model="year" type="year" value-format="YYYY" :editable="false" :clearable="false" aria-label="统计年份"/>
    </div>
    <div class="list">
      <p v-if="busy" class="blank" role="status">正在加载…</p>
      <p v-else-if="error" class="error">{{error}} <ElButton @click="$emit('retry')">重试</ElButton></p>
      <p v-else-if="empty" class="blank" role="status">{{year}} 年暂无成交</p>
      <slot v-else/>
      <footer>{{note}}</footer>
    </div>
  </section>
</template>
<style>
.report-title,.report .metrics { display:flex; align-items:center; flex-wrap:wrap; gap:12px; margin-bottom:20px }
.report-title { justify-content:space-between }
.report-title h1 { margin:0 }
.report-title .el-date-editor { width:124px }
.report .metrics { gap:0; padding:20px 0; background:#edf3ff; border-radius:12px }
.report .metrics > div { padding:0 4%; color:#465b79; font-size:14px; flex:1 }
.report .metrics > div + div { border-left:1px solid #cad9f4 }
.report strong { font-variant-numeric:tabular-nums }
.report .metrics strong { display:block; font-size:28px; color:var(--ink) }
.report .metrics div:first-child strong { color:var(--blue) }
.report footer { padding-top:16px; border-top:1px solid var(--rule); font-size:14px; color:var(--muted) }
@media(max-width:600px){
  .admin .report-title h1 { margin:0 }
  .report .metrics > div { font-size:12px; padding:0 2%; text-align:center }
  .report .metrics strong { font-size:19px }
}
</style>
