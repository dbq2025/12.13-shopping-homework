<script setup lang="ts">
import type {Card} from '../api/product'
defineProps<{item:Card}>()
</script>
<template>
<article class="goods">
<component :is="item.status==='ON_SALE'?'router-link':'div'" :to="'/products/'+item.id">
<img :src="item.cover" :alt="item.name" loading="lazy"/>
<small>{{item.categoryName}}</small>
<strong>{{item.name}}</strong>
<b>{{item.status==='ON_SALE'?'¥ '+item.minPrice:'已下架'}}</b>
</component>
<slot/>
</article>
</template>
