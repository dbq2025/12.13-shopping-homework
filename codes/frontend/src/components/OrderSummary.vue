<script setup lang="ts">
import type { Quote } from '../api/order'
defineProps<{quote:Quote}>()
</script>
<template>
  <div v-for="line in quote.items" :key="line.skuId" class="trade-row">
    <div class="grow"><strong>{{line.productName}}</strong><br>{{line.color}} · {{line.model}}</div>
    <span>¥ {{line.unitPrice}} × {{line.quantity}}</span>
    <b>¥ {{line.subtotal}}</b>
  </div>
  <div class="trade-row end">订单合计 <strong>¥ {{quote.amount}}</strong></div>
</template>
