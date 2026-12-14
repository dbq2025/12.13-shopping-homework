<script setup lang="ts">
import { ref } from 'vue'
import { ElButton, ElForm, ElFormItem, ElInput, ElMessage, type FormInstance } from 'element-plus'
import ShopIcon from '../../components/ShopIcon.vue'
import ProfileFields from '../../components/ProfileFields.vue'
import { useAuth } from '../../stores/auth'
import { saveProfile } from '../../api/user'
import { messageOf } from '../../utils/request'

const auth = useAuth()
const form = ref<FormInstance>()
const busy = ref(false)
const fields = ref({ nickname: auth.user!.nickname, phone: auth.user!.phone })
async function save() {
  if (busy.value || !await form.value?.validate().catch(() => false)) return
  busy.value = true
  try {
    const user = await saveProfile({ nickname: fields.value.nickname.trim(), phone: fields.value.phone?.trim() || null })
    if (!auth.token) return
    auth.user = user
    fields.value = { nickname: user.nickname, phone: user.phone }
    ElMessage.success('资料已保存')
  } catch (e) { ElMessage.error(messageOf(e)) }
  finally { busy.value = false }
}
</script>
<template>
  <section class="panel">
    <h1><ShopIcon name="user"/>个人资料</h1>
    <el-form ref="form" :model="fields" size="large" label-position="top" @submit.prevent="save">
      <el-form-item label="邮箱"><el-input :model-value="auth.user?.email" disabled /></el-form-item>
      <ProfileFields v-model="fields" />
      <el-button type="primary" native-type="submit" :loading="busy">保存资料</el-button>
    </el-form>
  </section>
</template>
