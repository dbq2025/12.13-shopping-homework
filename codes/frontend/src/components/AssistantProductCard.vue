<script setup lang="ts">
import ProductImage from './ProductImage.vue'
import type { AssistantProduct } from '../api/assistant'
defineProps<{ item:AssistantProduct; selected:boolean; disabled:boolean }>()
defineEmits<{ choose:[]; toggle:[] }>()
</script>
<template>
  <section>
  <router-link class="pick" :to="{path:'/products/'+item.id,query:{skuId:item.skuId}}" @click="$emit('choose')">
    <ProductImage :cover="item.cover" :alt="item.name" :color="item.color"/>
    <span><strong>{{ item.name }}</strong><small>{{ item.color }} · {{ item.model }}</small>
      <b>¥{{ item.price }}</b> <small>库存 {{ item.stock }}</small></span>
    <i>›</i>
  </router-link>
  <div class="evidence">
    <span>{{ item.reasons.slice(0,3).join(' · ') }}</span>
    <button :disabled="disabled && !selected" :aria-pressed="selected" @click="$emit('toggle')">{{ selected?'移出对比':'+ 对比' }}</button>
  </div>
  </section>
</template>
<style scoped>
section{background:white;border-radius:12px;margin-top:10px;border:1px solid #dfe8f7;overflow:hidden}
.evidence{display:flex;align-items:center;justify-content:space-between;gap:8px;border-top:1px solid #e9eff9;color:#435b7a;margin:0 10px;padding:6px 0;font-size:12px;line-height:1.65}
button{flex:none;background:none;border:0;padding:6px;color:var(--blue);cursor:pointer}
button[aria-pressed=true]{background:#edf4ff;border-radius:6px}
button:disabled{color:#8491a5;cursor:default}
.pick{display:grid;grid-template-columns:68px 1fr 12px;align-items:center;gap:10px;padding:10px;color:var(--ink);overflow-wrap:anywhere}
.pick:hover,.pick:focus-visible{background:#f6faff;text-decoration:none}
.pick img{width:68px;height:68px;object-fit:contain;border-radius:9px;background:#f4f7fd}
strong,small{display:block}
b,i{color:var(--blue)}
i{font:24px sans-serif}
small{color:#536887}
b+small{display:inline;margin-left:6px}
</style>
