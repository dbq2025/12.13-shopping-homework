<script setup lang="ts">
import { ref } from 'vue'
import CustomerSupport from '../components/CustomerSupport.vue'
import HeaderCom from '../components/HeaderCom.vue'
import ShoppingAssistant from '../components/ShoppingAssistant.vue'
const supportOpen = ref(false)
</script>
<template>
  <HeaderCom @support="supportOpen=true" />
  <CustomerSupport v-if="$route.name !== 'AdminLogin'" v-model="supportOpen" />
  <ShoppingAssistant v-if="$route.name === 'Home' || /^\/products(?:\/\d+)?\/?$/.test($route.path)" />
  <main class="front"><router-view :key="['/products','/favorites'].includes($route.path) ? $route.fullPath : $route.path" /></main>
</template>
