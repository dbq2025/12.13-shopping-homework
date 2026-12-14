<template>
  <section class="panel">
    <strong class="error-code">{{ $route.name === 'Forbidden' ? 403 : 404 }}</strong>
    <h1>{{ $route.name === 'Forbidden' ? '无权访问' : '页面不存在' }}</h1>
    <router-link to="/">返回首页</router-link>
  </section>
</template>
