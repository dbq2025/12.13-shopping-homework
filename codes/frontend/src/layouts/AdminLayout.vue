<script setup lang="ts">
import HeaderCom from '../components/HeaderCom.vue'
import SidebarCom from '../components/SidebarCom.vue'
</script>
<template>
  <HeaderCom />
  <div class="admin"><SidebarCom /><main><router-view /></main></div>
</template>
