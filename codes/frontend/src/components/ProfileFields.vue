<script setup lang="ts">
import { ElFormItem, ElInput } from 'element-plus'
import type { Profile } from '../types'
const model = defineModel<Profile>({ required: true })
function validate(_: unknown, value: string, done: (e?: Error) => void) {
  const length = Array.from(value.trim()).length
  done(length < 1 || length > 32 ? new Error('昵称须为 1–32 个字') : undefined)
}
</script>
<template>
  <el-form-item label="昵称" prop="nickname" :rules="[{ validator: validate, trigger: 'blur' }]">
    <el-input v-model="model.nickname" />
  </el-form-item>
  <el-form-item label="手机号（选填）" prop="phone">
    <el-input v-model="model.phone" type="tel" clearable />
  </el-form-item>
</template>
