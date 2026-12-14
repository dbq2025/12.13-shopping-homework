<script setup lang="ts">
import {ref,onMounted} from 'vue'
import {useRoute} from 'vue-router'
import {ElButton,ElPagination,ElMessage} from 'element-plus'
import {request,messageOf} from '../../utils/request'
import {products,type Card} from '../../api/product'
import type {Page} from '../../types'
import {useFavorites} from '../../stores/favorites'
import ProductCard from '../../components/ProductCard.vue'
import ProductFilter from '../../components/ProductFilter.vue'
const props=defineProps<{favorites?:boolean}>()
const keyword=String(useRoute().query.keyword||'').trim()
const initial=String(useRoute().query.categoryId||'')
const store=useFavorites(),data=ref<Page<Card>>(),error=ref(''),loading=ref(false)
let filter:Record<string,string>={...(initial?{categoryId:initial}:{}),...(keyword?{keyword}:{})}
let seq=0
async function load(page=1){
  const current=++seq
  loading.value=true
  error.value=''
  try{
    const params={page,size:12}
    const result=props.favorites?await request<Page<Card>>('GET','/favorites',params):await products({...filter,...params})
    if(current!==seq) return
    if(!result.records.length&&page>1) return await load(page-1)
    data.value=result
  }catch(e){if(current===seq) error.value=messageOf(e)}
  finally{if(current===seq) loading.value=false}
}
async function remove(id:string){
  try{await store.sync(id,'DELETE');await load(data.value?.page)}
  catch(e){ElMessage.error(messageOf(e))}
}
onMounted(()=>load())
</script>
<template>
<section class="shop">
<h1>{{favorites?'我的收藏':'全部商品'}}</h1>
<ProductFilter v-if="!favorites" :initial="initial" :keyword="keyword" @search="filter=$event;load()"/>
<p v-if="loading">正在加载…</p>
<p v-else-if="error">{{error}} <ElButton @click="load()">重试</ElButton></p>
<template v-else-if="data?.records.length">
<div class="grid"><ProductCard v-for="p in data.records" :key="p.id" :item="p">
<ElButton v-if="favorites" link @click="remove(p.id)">取消收藏</ElButton>
</ProductCard></div>
<ElPagination :current-page="data.page" :total="data.total" :page-size="12" layout="total,prev,pager,next" @current-change="load"/>
</template>
<p v-else>{{favorites?'还没有收藏商品':'没有匹配的商品，请调整筛选条件'}}</p>
</section>
</template>
