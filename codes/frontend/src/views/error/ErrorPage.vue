<template>
  <section class="panel">
    <h1>{{ $route.name === 'Forbidden' ? '403 · 无权访问' : '404 · 页面不存在' }}</h1>
    <router-link to="/">返回首页</router-link>
  </section>
</template>
