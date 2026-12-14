<script setup lang="ts">
import ShopIcon from './ShopIcon.vue'
const links=[
  ['products','box','商品管理'],['categories','grid','分类管理'],
  ['orders','orders','订单管理'],['users','user','用户管理'],
  ['statistics/sales','chart','月销量'],['statistics/categories','circle','分类成交'],
]
</script>
<template>
  <nav class="sidebar" aria-label="后台导航">
    <small>商城运营</small>
    <template v-for="[path,icon,name] in links" :key="path">
      <small v-if="icon==='chart'">数据分析</small>
      <router-link :to="'/admin/'+path" :class="{active:path==='orders' && $route.path.startsWith('/admin/orders/')}">
        <ShopIcon :name="icon"/>{{name}}
      </router-link>
    </template>
  </nav>
</template>
