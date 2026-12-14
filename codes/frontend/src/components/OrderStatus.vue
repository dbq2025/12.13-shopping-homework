<script setup lang="ts">
import { ElTag } from 'element-plus'
import { states, type State } from '../api/order'
defineProps<{status:State}>()
</script>
<template>
  <ElTag :type="status==='COMPLETED'?'success':status==='CANCELLED'?'info':status==='PENDING_PAYMENT'?'warning':'primary'">{{states[status]}}</ElTag>
</template>
