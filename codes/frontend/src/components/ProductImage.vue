<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {illustration} from '../utils/showcase'
const props=defineProps<{cover:string;color?:string;alt:string}>()
const failed=ref(0)
const sources=computed(()=>[illustration(props.cover,props.color),props.cover].filter(Boolean))
watch(sources,()=>failed.value=0)
</script>
<template>
  <img v-if="sources[failed]" :src="sources[failed]" :alt="alt" @error="failed++"/>
  <span v-else class="missing">暂无图片</span>
</template>
