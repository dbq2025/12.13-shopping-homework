<script setup lang="ts">
import HeaderCom from '../components/HeaderCom.vue'
</script>
<template>
  <HeaderCom />
  <main class="front"><router-view :key="$route.path==='/products' ? $route.fullPath : $route.path" /></main>
</template>
