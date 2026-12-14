<script setup lang="ts">
import {ElButton} from 'element-plus'
import type {Sku} from '../api/product'
const props=defineProps<{rows:Sku[]}>()
const selected=defineModel<Sku>({required:true})
function choose(color:string,model?:string){
  const match=props.rows.find(s=>s.color===color&&s.model===(model??selected.value.model))||props.rows.find(s=>s.color===color)
  if(match) selected.value=match
}
</script>
<template>
<p>颜色</p>
<ElButton v-for="c in new Set(rows.map(s=>s.color))" :key="c" :type="selected.color===c?'primary':'default'" @click="choose(c)">{{c}}</ElButton>
<p>型号</p>
<ElButton v-for="m in new Set(rows.map(s=>s.model))" :key="m" :disabled="!rows.some(s=>s.color===selected.color&&s.model===m)" :type="selected.model===m?'primary':'default'" @click="choose(selected.color,m)">{{m}}</ElButton>
</template>
