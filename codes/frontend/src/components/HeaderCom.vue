<script setup lang="ts">
import { ref } from 'vue'
import { ElButton, ElMessage } from 'element-plus'
import { useAuth } from '../stores/auth'
import { logout } from '../api/auth'
import { messageOf } from '../utils/request'

const auth = useAuth()
const busy = ref(false)
async function signOut() {
  busy.value = true
  try { await logout(); auth.clear() }
  catch (e) { ElMessage.error(messageOf(e)) }
  finally { busy.value = false }
}
</script>
<template>
  <header>
    <router-link class="brand" to="/">
      <svg width="34" height="34" viewBox="0 0 40 40" aria-hidden="true">
        <rect width="40" height="40" rx="11" fill="currentColor"/>
        <path d="M10 15h20l2 17H8zM15 17v-4a5 5 0 0 1 10 0v4" fill="none" stroke="white" stroke-width="2.6" stroke-linejoin="round"/>
        <path d="M23 18l-7 7h4l-2 5 7-8h-4z" fill="white"/>
      </svg>校园数码商城
    </router-link>
    <nav>
      <router-link to="/products">全部商品</router-link>
      <router-link v-if="auth.user?.role==='USER'" to="/favorites">我的收藏</router-link>
      <template v-if="auth.user?.role==='USER'">
        <router-link to="/cart">购物车</router-link>
        <router-link to="/orders">我的订单</router-link>
      </template>
      <template v-if="auth.user">
      <router-link v-if="auth.user.role === 'ADMIN'" to="/admin/users">用户管理</router-link>
      <router-link to="/profile">个人资料</router-link>
      <el-button text :loading="busy" @click="signOut">退出登录</el-button>
    </template>
    <router-link v-else-if="$route.name === 'AdminLogin'" to="/login">用户登录</router-link>
    <template v-else><router-link to="/login">登录</router-link><router-link to="/admin/login">管理员登录</router-link></template></nav>
  </header>
</template>
