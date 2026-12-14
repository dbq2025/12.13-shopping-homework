<script setup lang="ts">
import { ElButton, ElInput, ElInputNumber } from 'element-plus'
import type { Sku } from '../api/product'
const rows=defineModel<Sku[]>({required:true})
</script>
<template>
<p>商品规格 · 已保存的颜色和型号如需变更，请移除后新增</p>
<div v-for="(s,i) in rows" :key="s.id||i" class="sku">
<ElInput v-model.trim="s.color" :disabled="!!s.id" placeholder="颜色"/>
<ElInput v-model.trim="s.model" :disabled="!!s.id" placeholder="型号"/>
<ElInput v-model.trim="s.price" placeholder="单价（元）"/>
<ElInputNumber v-model="s.stock" :min="0" :precision="0" controls-position="right" aria-label="库存" placeholder="库存"/>
<ElButton link type="danger" :disabled="rows.length===1" @click="rows.splice(i,1)">移除</ElButton>
</div>
<ElButton @click="rows.push({color:'',model:'',stock:0,price:''})">添加规格</ElButton>
</template>
