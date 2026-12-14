<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import type {Card} from '../api/product'
import {illustration} from '../utils/showcase'
const props=defineProps<{item:Card}>()
const failed=ref(0)
watch(()=>props.item.cover,()=>failed.value=0)
const source=computed(()=>[illustration(props.item.cover),props.item.cover].filter(Boolean)[failed.value])
</script>
<template>
  <article class="goods">
    <component :is="item.status==='ON_SALE'?'router-link':'div'" :to="'/products/'+item.id">
      <div class="photo">
        <img v-if="source" :src="source" :alt="item.name" loading="lazy" @error="failed++"/>
        <span v-else>暂无图片</span>
      </div>
      <strong :title="item.name">{{item.name}}</strong>
      <b v-if="item.status==='ON_SALE'">¥{{item.minPrice}} <small>起</small></b>
      <small v-else>已下架</small>
    </component>
    <slot/>
  </article>
</template>
<style scoped>
.goods { padding:0; box-shadow:none; background:none }
.goods a { display:block; text-decoration:none }
.photo { display:grid; place-items:center; aspect-ratio:1.43; background:#edf2f8; border-radius:15px; overflow:hidden; color:#51627b }
.photo img { width:100%; height:100%; min-height:0; aspect-ratio:auto; margin:0; background:none; object-fit:contain; padding:4% }
.goods strong { margin:12px 0 2px; font-size:17px; color:var(--ink) }
.goods b { color:var(--blue); font-size:19px; font-variant-numeric:tabular-nums }
.goods small { font-size:13px; font-weight:400 }
a:hover strong { color:var(--blue) }
@media(max-width:600px){.goods strong { font-size:15px }.photo {aspect-ratio:1.1}}
</style>
