<script setup lang="ts">
import HeaderCom from '../components/HeaderCom.vue'
</script>
<template>
  <HeaderCom />
  <main class="front"><router-view :key="['/products','/favorites'].includes($route.path) ? $route.fullPath : $route.path" /></main>
</template>
