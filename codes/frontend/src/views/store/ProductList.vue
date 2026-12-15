<script setup lang="ts">
import {ref,onMounted} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {ElButton,ElPagination,ElMessage} from 'element-plus'
import {request,messageOf} from '../../utils/request'
import {products,type Card} from '../../api/product'
import type {Page} from '../../types'
import {useFavorites} from '../../stores/favorites'
import ProductCard from '../../components/ProductCard.vue'
import ProductFilter from '../../components/ProductFilter.vue'
const props=defineProps<{favorites?:boolean}>()
const route=useRoute(),router=useRouter()
const filter:Record<string,string>={}
for(const key of ['categoryId','keyword','minPrice','maxPrice']){
  const value=route.query[key]
  if(typeof value==='string'&&value.trim()) filter[key]=value.trim()
}
const pageSize=props.favorites?12:20
const start=Number(route.query.page)||1
const store=useFavorites(),data=ref<Page<Card>>(),error=ref(''),loading=ref(false)
function search(query:Record<string,string>,page=1){
  return router.push({path:route.path,query:{...query,page:page>1?String(page):undefined}})
}
let seq=0
async function load(page=1){
  const current=++seq
  loading.value=true
  error.value=''
  try{
    const params={page,size:pageSize}
    const result=props.favorites?await request<Page<Card>>('GET','/favorites',params):await products({...filter,...params})
    if(current!==seq) return
    if(!result.records.length&&page>1) return await router.replace({path:route.path,query:{...filter,page:Math.max(1,Math.ceil(result.total/pageSize))}})
    data.value=result
  }catch(e){if(current===seq) error.value=messageOf(e)}
  finally{if(current===seq) loading.value=false}
}
async function remove(id:string){
  try{await store.sync(id,'DELETE');await load(data.value?.page)}
  catch(e){ElMessage.error(messageOf(e))}
}
onMounted(()=>load(Number.isSafeInteger(start)&&start>0?start:1))
</script>
<template>
<section class="shop collection">
<h1>{{favorites?'我的收藏':filter.keyword?'“'+filter.keyword+'” 的搜索结果':'全部商品'}} <small v-if="data">共 {{data.total}} 件</small></h1>
<ProductFilter v-if="!favorites" :initial="filter.categoryId" :keyword="filter.keyword" :min="filter.minPrice" :max="filter.maxPrice" @search="search"/>
<p v-if="loading">正在加载…</p>
<p v-else-if="error">{{error}} <ElButton @click="load(start)">重试</ElButton></p>
<template v-else-if="data?.records.length">
<div class="grid"><ProductCard v-for="p in data.records" :key="p.id" :item="p">
<ElButton v-if="favorites" link @click="remove(p.id)">取消收藏</ElButton>
</ProductCard></div>
<ElPagination :current-page="data.page" :total="data.total" :page-size="pageSize" layout="total,prev,pager,next" @current-change="search(filter,$event)"/>
</template>
<p class="blank" v-else>{{favorites?'还没有收藏商品':'没有匹配的商品，请调整筛选条件'}}　<router-link to="/products">浏览全部商品</router-link></p>
</section>
</template>
