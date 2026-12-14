<script setup lang="ts">
import {ref,onMounted} from 'vue'
import {ElButton} from 'element-plus'
import {categories,home,type Category,type Card} from '../../api/product'
import {messageOf} from '../../utils/request'
import ProductCard from '../../components/ProductCard.vue'
import ShopIcon from '../../components/ShopIcon.vue'
import StudyDesk from '../../components/StudyDesk.vue'
const groups=ref<Category[]>([]), data=ref<{banners:Card[];products:Card[]}>(),error=ref('')
async function load(){
  error.value=''
  try{ [groups.value,data.value]=await Promise.all([categories(),home()]) }
  catch(e){error.value=messageOf(e)}
}
onMounted(load)
</script>
<template>
  <section class="shop storefront">
    <p v-if="error" role="alert">{{error}} <ElButton @click="load">重试</ElButton></p>
    <template v-else-if="data">
      <nav class="catalog" aria-label="商品分类">
        <router-link to="/products"><ShopIcon name="grid"/>全部商品</router-link>
        <router-link v-for="c in groups" :key="c.id" :to="{path:'/products',query:{categoryId:c.id}}">
          <ShopIcon :name="c.name"/>{{c.name}}
        </router-link>
      </nav>
      <StudyDesk v-if="data.banners.length" :items="data.banners"/>
      <div class="latest">
        <h1>最新上架</h1>
        <router-link to="/products">查看全部 <ShopIcon name="next"/></router-link>
      </div>
      <div class="grid"><ProductCard v-for="p in data.products" :item="p" :key="p.id"/></div>
      <p v-if="!data.products.length">暂无上架商品</p>
    </template>
    <p v-else role="status">正在加载商品…</p>
  </section>
</template>
<style scoped>
:global(.front:has(.storefront)) { padding:0 4% 48px; background:white }
.storefront { width:min(1240px,100%) }
.catalog,.latest,.storefront nav a,.latest a { display:flex;align-items:center }
.catalog { gap:12px 44px; flex-wrap:wrap; padding:18px 0; font-weight:600 }
.catalog a,.latest a { color:var(--ink); gap:8px }
.catalog a:hover,.latest a:hover { text-decoration:none;color:var(--blue) }
.catalog a:first-child { color:var(--blue) }
.latest { justify-content:space-between; margin:30px 0 17px }
.latest h1 { margin:0; font-size:26px }
.latest a { font-size:14px; gap:3px; color:#455771 }
.latest svg { width:16px }
@media(max-width:850px){
  .catalog { justify-content:space-between; gap:12px; font-size:14px }
  .grid { grid-template-columns:repeat(3,minmax(0,1fr));gap:20px 12px }
}
@media(max-width:600px){
  .catalog { padding:13px 0; gap:8px; font-size:13px }
  .catalog a { flex-direction:column; gap:4px!important }
  .grid { grid-template-columns:repeat(2,minmax(0,1fr)) }
  .latest { margin:20px 0 12px }
  .latest h1 { font-size:21px }
}
</style>
