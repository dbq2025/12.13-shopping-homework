<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuth } from '../stores/auth'
import { logout } from '../api/auth'
import { messageOf } from '../utils/request'
import ShopIcon from './ShopIcon.vue'

defineEmits<{ support: [] }>()
const route=useRoute(), router=useRouter(), auth=useAuth()
const keyword=ref(''), busy=ref(false)
watch(()=>route.query.keyword, value=>{
  keyword.value=typeof value==='string'?value:''
},{immediate:true})
function search(){
  router.push({path:'/products',query:{keyword:keyword.value.trim()||undefined}})
}
async function signOut() {
  busy.value = true
  try { await logout(); auth.clear() }
  catch (e) { ElMessage.error(messageOf(e)) }
  finally { busy.value = false }
}
</script>
<template>
  <header class="mast">
    <router-link class="brand" to="/">
      <svg width="38" height="38" viewBox="0 0 40 40" aria-hidden="true">
        <path fill="currentColor" d="M2 11 20 3l18 8-18 8zM4 15l14 6v16L4 30zm32 0-14 6v16l14-7z"/>
        <path fill="white" d="m20 8 6 3-6 3-6-3zM8 21l6 3v3l-6-3z"/>
      </svg>校园数码商城 <small v-if="route.meta.admin">管理后台</small>
    </router-link>
    <form v-if="!route.meta.admin" class="quick" role="search" @submit.prevent="search">
      <input v-model="keyword" type="search" placeholder="搜索商品名称" aria-label="搜索商品名称"/>
      <button aria-label="搜索"><ShopIcon name="search"/></button>
    </form>
    <nav aria-label="账号导航">
      <button v-if="!route.meta.admin && route.name!=='AdminLogin'" aria-haspopup="dialog" @click="$emit('support')">智能客服</button>
      <router-link v-if="route.path!=='/'" to="/products">全部商品</router-link>
      <template v-if="auth.user?.role!=='ADMIN'">
        <router-link to="/favorites" aria-label="我的收藏"><ShopIcon name="heart"/><span>收藏</span></router-link>
        <router-link to="/cart" aria-label="购物车"><ShopIcon name="cart"/><span>购物车</span></router-link>
        <router-link v-if="auth.user" to="/orders">我的订单</router-link>
      </template>
      <template v-if="auth.user">
        <router-link v-if="auth.user.role==='ADMIN'&&!route.meta.admin" to="/admin/users">管理后台</router-link>
        <router-link to="/profile">个人资料</router-link>
        <button :disabled="busy" @click="signOut">退出登录</button>
      </template>
      <template v-else>
        <router-link class="signin" to="/login"><ShopIcon name="user"/>登录</router-link>
        <router-link v-if="route.name!=='AdminLogin'" class="staff" to="/admin/login">管理员登录</router-link>
      </template>
    </nav>
  </header>
</template>
<style scoped>
.mast { padding:14px max(4%, (100% - 1240px)/2); gap:16px 3%; color:var(--ink); font-size:14px }
.brand { font-size:21px; letter-spacing:-.6px; gap:8px }
.brand small { font-size:14px; color:var(--blue); border-left:1px solid #dbe2ed; padding-left:12px }
nav a.router-link-active { color:var(--blue) }
.brand svg { color:var(--blue) }
a,button { display:inline-flex; align-items:center; gap:6px; color:inherit; white-space:nowrap }
button { background:none; border:0; padding:0; font:inherit; cursor:pointer }
a:hover,button:hover { color:var(--blue); text-decoration:none }
nav { gap:20px }
.quick { background:#f3f6fa; display:flex; align-items:center; border-radius:24px; flex:1 1 185px; max-width:460px; margin-inline:auto; padding-left:20px }
.quick:focus-within { outline:2px solid var(--blue) }
.quick input { font:inherit; background:transparent; border:0; outline:none; min-width:0; flex:1 }
.quick button { padding:11px 16px }
.signin { color:var(--blue); font-weight:600 }
.staff { font-size:13px; color:#51627b; padding-left:18px; border-left:1px solid #dae2ef }
@media(max-width:1050px){
  .mast { justify-content:space-between; gap:10px }
  .quick { order:3; flex-basis:100%; max-width:none }
  nav { gap:12px }
}
@media(max-width:680px){
  .mast { padding:10px 4%; font-size:13px }
  .brand { font-size:16px; gap:4px }
  .brand svg { width:28px;height:28px }
  nav { gap:10px }
  nav span,.signin svg { display:none }
  .staff { padding-left:8px; font-size:12px }
  .quick button { padding:8px 14px }
}
@media(max-width:365px){ .mast nav { width:100%;justify-content:space-between } }
</style>
