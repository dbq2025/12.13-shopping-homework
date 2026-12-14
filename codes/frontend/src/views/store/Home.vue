<script setup lang="ts">
import {ref,onMounted} from 'vue'
import {ElCarousel,ElCarouselItem,ElButton} from 'element-plus'
import {categories,home,type Category,type Card} from '../../api/product'
import {messageOf} from '../../utils/request'
import ProductCard from '../../components/ProductCard.vue'
const groups=ref<Category[]>([]), data=ref<{banners:Card[];products:Card[]}>(),error=ref('')
async function load(){
  error.value=''
  try{ [groups.value,data.value]=await Promise.all([categories(),home()]) }
  catch(e){error.value=messageOf(e)}
}
onMounted(load)
</script>
<template>
<section class="shop">
<div v-if="error">{{error}} <ElButton @click="load">重试</ElButton></div>
<template v-else-if="data">
<nav class="groups"><router-link to="/products">全部商品</router-link><router-link v-for="c in groups" :key="c.id" :to="{path:'/products',query:{categoryId:c.id}}">{{c.name}}</router-link></nav>
<ElCarousel v-if="data.banners.length" height="clamp(225px,27vw,340px)" :interval="5500">
<ElCarouselItem v-for="(b,index) in data.banners" :key="b.id">
<router-link class="banner" :to="'/products/'+b.id">
<div><small>校园精选　/　{{b.categoryName}}</small><h2>{{b.name}}</h2><strong>¥ {{b.minPrice}} 起　→</strong></div>
<img :src="b.cover" :fetchpriority="index===0?'high':'low'" alt=""/>
</router-link>
</ElCarouselItem></ElCarousel>
<h1>最新上架</h1>
<div class="grid"><ProductCard v-for="p in data.products" :item="p" :key="p.id"/></div>
<p v-if="!data.products.length">暂无上架商品</p>
</template><p v-else>正在加载…</p>
</section>
</template>
