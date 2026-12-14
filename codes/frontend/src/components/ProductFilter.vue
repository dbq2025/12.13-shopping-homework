<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElInput, ElSelect, ElOption, ElButton, ElMessage } from 'element-plus'
import { categories, pricePattern, money, type Category } from '../api/product'
import { messageOf } from '../utils/request'
const props=defineProps<{admin?:boolean; initial?:string; keyword?:string; min?:string; max?:string}>()
const emit=defineEmits<{search:[params:Record<string,string>]}>()
const options=ref<Category[]>([])
const fields=reactive({keyword:props.keyword||'',categoryId:props.initial||'',minPrice:props.min||'',maxPrice:props.max||'',status:''})
async function load(){
  try { options.value=await categories() } catch(e){ ElMessage.error(messageOf(e)) }
}
onMounted(load)
function clear(){
  Object.assign(fields,{keyword:'',categoryId:'',minPrice:'',maxPrice:'',status:''})
  search()
}
function search(){
  const params:Record<string,string>={}
  for(const [key,value] of Object.entries(fields)){
    if(!value?.trim()) continue
    if(key.endsWith('Price')){
      if(!pricePattern.test(value)) return ElMessage.warning('价格最多两位小数')
      params[key]=money(value)
    }else params[key]=value.trim()
  }
  if(Number(params.minPrice)>Number(params.maxPrice)) return ElMessage.warning('最低价不能高于最高价')
  emit('search',params)
}
</script>
<template>
<form class="filters" @submit.prevent="search">
  <ElInput v-model="fields.keyword" placeholder="搜索商品名称" clearable />
  <ElSelect v-model="fields.categoryId" clearable placeholder="全部分类" @focus="!options.length && load()">
    <ElOption v-for="c in options" :key="c.id" :value="c.id" :label="c.name"/>
  </ElSelect>
  <ElInput v-model.trim="fields.minPrice" style="width:105px" placeholder="最低价"/>
  <ElInput v-model.trim="fields.maxPrice" style="width:105px" placeholder="最高价"/>
  <ElSelect v-if="admin" v-model="fields.status" clearable placeholder="全部状态">
    <ElOption value="ON_SALE" label="已上架"/><ElOption value="OFF_SALE" label="已下架"/>
  </ElSelect>
  <ElButton type="primary" native-type="submit">搜索</ElButton>
  <ElButton text @click="clear">重置</ElButton>
</form>
</template>
