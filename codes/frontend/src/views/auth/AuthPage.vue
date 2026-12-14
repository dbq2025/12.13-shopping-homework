<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElButton, ElInput, ElForm, ElFormItem, ElMessage, type FormInstance } from 'element-plus'
import { login, register } from '../../api/auth'
import { ApiError, messageOf } from '../../utils/request'
import { useAuth } from '../../stores/auth'
import CaptchaImage from '../../components/CaptchaImage.vue'
import headphones from '../../styles/headphones.svg'

const route = useRoute()
const router = useRouter()
const auth = useAuth()
const signup = route.name === 'Register'
const admin = route.name === 'AdminLogin'
const title = signup ? '创建账号' : admin ? '管理员登录' : '用户登录'
const form = ref<FormInstance>()
const picture = ref<InstanceType<typeof CaptchaImage>>()
const busy = ref(false)
const error = ref('')
const fields = reactive({ email: '', password: '', captchaId: '', captchaCode: '' })
function setCaptcha(id: string) {
  fields.captchaId = id
  fields.captchaCode = ''
  form.value?.clearValidate('captchaCode')
}
function passwordValid(_: unknown, value: string, done: (e?: Error) => void) {
  const n = new TextEncoder().encode(value).length
  done(signup && (n < 8 || n > 64) ? new Error('密码须为 8–64 个 UTF-8 字节') : undefined)
}
async function submit() {
  if (busy.value) return
  error.value = ''
  if (!await form.value?.validate().catch(() => false)) return
  if (!fields.captchaId) { error.value = '请重新加载验证码'; return }
  busy.value = true
  try {
    const body = { ...fields, email: fields.email.trim().toLowerCase() }
    if (signup) {
      await register(body)
      ElMessage.success('注册成功，请登录')
      await router.replace('/login')
    } else {
      auth.start(await login(body, admin))
      const next=route.query.redirect
      const local=typeof next==='string' && /^\/(?!\/)/.test(next) && !/[\\\x00-\x1f]/.test(next)
      await router.replace(admin ? '/admin/users' : local ? next : '/profile')
    }
  } catch (e) {
    error.value = e instanceof ApiError && e.status === 409 ? '邮箱已注册，请直接登录' : messageOf(e)
    await picture.value?.refresh()
  } finally { busy.value = false }
}
</script>
<template>
  <section class="access">
    <div class="art"><img :src="headphones" alt=""></div>
    <div class="access-form">
      <h1>{{ title }}</h1>
      <p v-if="admin">请使用管理员账号进入后台</p>
      <p v-else-if="signup">已有账号？ <router-link to="/login">去登录</router-link></p>
      <p v-else>还没有账号？ <router-link to="/register">立即注册</router-link></p>
      <el-form ref="form" :model="fields" label-position="top" size="large" @submit.prevent="submit">
        <el-form-item label="邮箱" prop="email" :rules="[{ required: true, type: 'email', message: '请输入有效邮箱', trigger: 'blur' }]">
          <el-input v-model.trim="fields.email" placeholder="请输入邮箱" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码" prop="password" :rules="[{ required: true, message: '请输入密码' }, { validator: passwordValid, trigger: 'blur' }]">
          <el-input v-model="fields.password" type="password" show-password :autocomplete="signup ? 'new-password' : 'current-password'" :placeholder="signup ? '8–64 个 UTF-8 字节' : '请输入密码'" />
        </el-form-item>
        <el-form-item label="图形验证码" prop="captchaCode" :rules="[{ required: true, message: '请输入验证码' }]">
          <div class="code-row">
            <el-input v-model.trim="fields.captchaCode" placeholder="请输入验证码" autocomplete="off" />
            <CaptchaImage ref="picture" @change="setCaptcha" />
          </div>
        </el-form-item>
        <p class="error" v-if="error" role="alert">{{ error }}</p>
        <el-button type="primary" native-type="submit" :loading="busy">{{ signup ? '注册' : '登录' }}</el-button>
      </el-form>
    </div>
  </section>
</template>
