<script setup lang="ts">
import {ref,onMounted,watch} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {ElButton,ElMessage,ElInputNumber} from 'element-plus'
import {product,type Detail,type Sku} from '../../api/product'
import {useAuth} from '../../stores/auth'
import {useFavorites} from '../../stores/favorites'
import {messageOf} from '../../utils/request'
import SkuSelector from '../../components/SkuSelector.vue'
const route=useRoute(),router=useRouter(),auth=useAuth(),store=useFavorites()
const id=String(route.params.id),data=ref<Detail>(),sku=ref<Sku>(),image=ref(''),error=ref(''),busy=ref(false)
import {addItem} from '../../api/cart'

const quantity=ref(1)
watch(sku,()=>{quantity.value=1})
async function buy(direct:boolean){
  if(!auth.user) return router.push({path:'/login',query:{redirect:route.fullPath}})
  if(!sku.value?.id || !quantity.value || busy.value) return
  const skuId=sku.value.id
  if(direct) return router.push({path:'/checkout',query:{skuId,quantity:quantity.value}})
  busy.value=true
  try{await addItem(skuId,quantity.value); ElMessage.success('已加入购物车')}
  catch(e){ElMessage.error(messageOf(e))}
  finally{busy.value=false}
}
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
<div class="filters" v-if="auth.user?.role!=='ADMIN'">
  <ElInputNumber aria-label="购买数量" v-model="quantity" :min="1" :max="sku.stock||1" step-strictly :disabled="!sku.stock"/>
  <ElButton :disabled="!sku.stock||!quantity||busy" @click="buy(false)">加入购物车</ElButton>
  <ElButton type="primary" :disabled="!sku.stock||!quantity||busy" @click="buy(true)">立即购买</ElButton>
</div>
<p style="white-space:pre-wrap">{{data.description}}</p></div>
</div><p v-else>正在加载…</p>
</section>
</template>
