<script setup lang="ts">
import {ref,onMounted} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {ElButton,ElMessage} from 'element-plus'
import {product,type Detail,type Sku} from '../../api/product'
import {useAuth} from '../../stores/auth'
import {useFavorites} from '../../stores/favorites'
import {messageOf} from '../../utils/request'
import SkuSelector from '../../components/SkuSelector.vue'
const route=useRoute(),router=useRouter(),auth=useAuth(),store=useFavorites()
const id=String(route.params.id),data=ref<Detail>(),sku=ref<Sku>(),image=ref(''),error=ref(''),busy=ref(false)
async function favorite(check=false){
  if(!auth.user) return router.push({path:'/login',query:{redirect:route.fullPath}})
  busy.value=true
  try{await store.sync(id,check?'GET':store.flags[id]?'DELETE':'PUT')}
  catch(e){ElMessage.error(messageOf(e))}
  finally{busy.value=false}
}
async function load(){
  error.value=''
  try{
    const result=await product(id)
    data.value=result
    sku.value=result.skus.find(s=>s.stock>0)||result.skus[0]
    image.value=result.cover
    if(auth.user?.role==='USER') await favorite(true)
  }catch(e){error.value=messageOf(e)}
}
onMounted(load)
</script>
<template>
<section class="shop">
<p v-if="error">{{error}} <ElButton @click="load">重试</ElButton></p>
<div class="detail" v-else-if="data&&sku">
<div><img class="hero" :src="image" :alt="data.name"/>
<button v-for="url in new Set([data.cover,...data.images])" :key="url" @click="image=url"><img class="thumb" :src="url" alt="切换图片"/></button></div>
<div><small>{{data.categoryName}}</small><h1>{{data.name}}</h1>
<b>¥ {{sku.price}}</b>　{{sku.stock?'库存 '+sku.stock+' 件':'暂时缺货'}}
<SkuSelector v-model="sku" :rows="data.skus"/>
<p v-if="auth.user?.role!=='ADMIN'"><ElButton :loading="busy" @click="favorite()">{{store.flags[id]?'取消收藏':'收藏商品'}}</ElButton></p>
<p style="white-space:pre-wrap">{{data.description}}</p></div>
</div><p v-else>正在加载…</p>
</section>
</template>
