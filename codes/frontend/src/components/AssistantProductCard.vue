<script setup lang="ts">
import ProductImage from './ProductImage.vue'
import type { AssistantProduct } from '../api/assistant'
defineProps<{ item:AssistantProduct }>()
defineEmits<{ choose:[] }>()
</script>
<template>
  <router-link class="pick" :to="{path:'/products/'+item.id,query:{skuId:item.skuId}}" @click="$emit('choose')">
    <ProductImage :cover="item.cover" :alt="item.name" :color="item.color"/>
    <span><strong>{{ item.name }}</strong><small>{{ item.color }} · {{ item.model }}</small>
      <b>¥{{ item.price }}</b> <small>库存 {{ item.stock }}</small></span>
    <i>›</i>
  </router-link>
</template>
<style scoped>
.pick{display:grid;grid-template-columns:68px 1fr 12px;align-items:center;gap:10px;padding:10px;margin-top:9px;background:white;border:1px solid #dfe8f7;border-radius:14px;color:var(--ink);overflow-wrap:anywhere}
.pick:hover,.pick:focus-visible{border-color:var(--blue);text-decoration:none}
.pick img{width:68px;height:68px;object-fit:contain;border-radius:9px;background:#f4f7fd}
strong,small{display:block}
b,i{color:var(--blue)}
i{font:24px sans-serif}
small{color:#536887}
b+small{display:inline;margin-left:6px}
</style>
