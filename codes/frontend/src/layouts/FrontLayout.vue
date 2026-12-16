<script setup lang="ts">
import { onBeforeUnmount } from 'vue'
import { useSupport } from '../stores/support'
import CustomerSupport from '../components/CustomerSupport.vue'
import HeaderCom from '../components/HeaderCom.vue'
import ShoppingAssistant from '../components/ShoppingAssistant.vue'
const support = useSupport()
onBeforeUnmount(() => { support.open = false })
</script>
<template>
  <HeaderCom @support="support.open=true" />
  <CustomerSupport v-if="$route.name !== 'AdminLogin'" v-model="support.open" />
  <ShoppingAssistant v-if="$route.name === 'Home' || /^\/products(?:\/\d+)?\/?$/.test($route.path)" />
  <main class="front"><router-view :key="['/products','/favorites'].includes($route.path) ? $route.fullPath : $route.path" /></main>
</template>
