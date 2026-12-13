<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { captcha } from '../api/auth'

const emit = defineEmits<{ change: [id: string] }>()
const image = ref('')
const busy = ref(false)
let timer: number
async function refresh() {
  if (busy.value) return
  clearTimeout(timer)
  busy.value = true
  image.value = ''
  emit('change', '')
  try {
    const data = await captcha()
    image.value = data.image
    emit('change', data.captchaId)
    timer = window.setTimeout(refresh, data.expiresIn * 1000)
  } catch { image.value = '' }
  finally { busy.value = false }
}
onMounted(refresh)
onUnmounted(() => clearTimeout(timer))
defineExpose({ refresh })
</script>
<template>
  <button type="button" class="captcha" title="点击刷新验证码" :disabled="busy" @click="refresh">
    <img v-if="image" :src="image" alt="点击刷新验证码">
    <span v-else>{{ busy ? '加载中…' : '加载失败，重试' }}</span>
  </button>
</template>
