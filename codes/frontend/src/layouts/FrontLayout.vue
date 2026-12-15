<script setup lang="ts">
import HeaderCom from '../components/HeaderCom.vue'
import ShoppingAssistant from '../components/ShoppingAssistant.vue'
</script>
<template>
  <HeaderCom />
  <ShoppingAssistant v-if="$route.name === 'Home' || /^\/products(?:\/\d+)?\/?$/.test($route.path)" />
  <main class="front"><router-view :key="['/products','/favorites'].includes($route.path) ? $route.fullPath : $route.path" /></main>
</template>
