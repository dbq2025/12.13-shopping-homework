<script setup lang="ts">
import {computed,ref,onMounted,onUnmounted,watch} from 'vue'
import {useAssistant} from '../../stores/assistant'
import {useRoute,useRouter} from 'vue-router'
import {ElButton,ElMessage,ElInputNumber} from 'element-plus'
import {product,type Detail,type Sku} from '../../api/product'
import {useAuth} from '../../stores/auth'
import {useFavorites} from '../../stores/favorites'
import {messageOf} from '../../utils/request'
import SkuSelector from '../../components/SkuSelector.vue'
const route=useRoute(),router=useRouter(),auth=useAuth(),store=useFavorites()
const id=String(route.params.id),data=ref<Detail>(),sku=ref<Sku>(),image=ref(''),error=ref(''),busy=ref(false)
import ProductImage from '../../components/ProductImage.vue'
import ShopIcon from '../../components/ShopIcon.vue'
import {illustration} from '../../utils/showcase'
import {addItem} from '../../api/cart'

const quantity=ref(1)
const assistant=useAssistant()
watch(sku, selected=>{
  assistant.currentLabel=selected ? [data.value?.name,selected.color,selected.model].join(" · ") : ""
  assistant.current=selected?.id ? {productId:id,skuId:selected.id} : undefined
  // 手动换规格后同步导购链接，保证再次点击原卡片也会触发定位。
  if(selected?.id && route.params.id===id && route.query.skuId!==undefined && route.query.skuId!==selected.id){
    void router.replace({query:{...route.query,skuId:selected.id}})
  }
})
onUnmounted(()=>{assistant.current=undefined;assistant.currentLabel=""})
function selectRequestedSku(){
  if(!data.value || route.params.id!==id) return
  const rows=data.value.skus
  const requested=route.query.skuId
  const match=rows.find(s=>s.id===requested && s.stock>0)
  if(requested!==undefined && !match) ElMessage.warning('所选规格已失效或缺货，已显示默认规格')
  sku.value=match||rows.find(s=>s.stock>0)||rows[0]
}
watch(()=>route.query.skuId,selectRequestedSku)
const colors=computed(()=>{
  if(!data.value||!illustration(data.value.cover)) return []
  return [...new Set(data.value.skus.map(s=>s.color))].filter(color=>/黑|白/.test(color))
})
function showColor(color:string){
  const rows=data.value?.skus.filter(s=>s.color===color)
  if(!rows?.length) return
  sku.value=rows.find(s=>s.model===sku.value?.model)??rows[0]
  image.value=data.value!.cover
}
watch(sku,()=>{quantity.value=1;image.value=data.value?.cover||''})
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
    selectRequestedSku()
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
  <div class="gallery">
    <ProductImage class="hero" :cover="image" :color="sku.color" :alt="data.name"/>
    <button v-for="color in colors" :key="color" :aria-pressed="image===data.cover&&sku.color===color" @click="showColor(color)">
      <ProductImage class="thumb" :cover="data.cover" :color="color" :alt="'选择'+color"/>
    </button>
    <button v-for="url in new Set([data.cover,...data.images].filter(url=>!colors.length||url!==data?.cover))" :key="url" :aria-pressed="image===url" @click="image=url">
      <ProductImage class="thumb" :cover="url" :color="sku.color" alt="切换图片"/>
    </button>
    <small v-if="illustration(image)">商品示意图</small>
  </div>
  <div class="purchase">
    <router-link :to="{path:'/products',query:{categoryId:data.categoryId}}">{{data.categoryName}}</router-link>
    <h1>{{data.name}}</h1>
    <div class="offer"><b>¥ {{sku.price}}</b>
      <span :class="sku.stock?'available':'error'">{{sku.stock?'库存 '+sku.stock+' 件':'暂时缺货'}}</span>
    </div>
    <div class="variants"><SkuSelector v-model="sku" :rows="data.skus"/></div>
    <template v-if="auth.user?.role!=='ADMIN'">
      <div class="quantity">数量
        <ElInputNumber aria-label="购买数量" v-model="quantity" :min="1" :max="sku.stock||1" step-strictly :disabled="!sku.stock"/>
        <ElButton text :disabled="busy" :aria-pressed="!!store.flags[id]" @click="favorite()"><ShopIcon name="heart"/>{{store.flags[id]?'取消收藏':'收藏商品'}}</ElButton>
      </div>
      <div class="buy">
        <ElButton type="primary" plain :disabled="!sku.stock||!quantity||busy" @click="buy(false)"><ShopIcon name="cart"/>加入购物车</ElButton>
        <ElButton type="primary" :disabled="!sku.stock||!quantity||busy" @click="buy(true)">立即购买</ElButton>
      </div>
    </template>
    <p class="description">{{data.description}}</p>
  </div>
</div><p v-else>正在加载…</p>
</section>
</template>
