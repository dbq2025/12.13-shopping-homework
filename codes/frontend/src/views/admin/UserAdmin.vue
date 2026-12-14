<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  ElButton, ElDialog, ElForm, ElInput, ElMessage, ElMessageBox, ElOption, ElPagination,
  ElSelect, ElTable, ElTableColumn, ElTag, type FormInstance,
} from 'element-plus'
import ProfileFields from '../../components/ProfileFields.vue'
import { users, editUser } from '../../api/admin'
import { messageOf } from '../../utils/request'
import type { Filter, User, Profile, UserPatch } from '../../types'

const filter = reactive<Filter>({ page: 1, size: 20 })
const records = ref<User[]>([])
const total = ref(0)
const busy = ref(false)
const saving = ref(false)
const error = ref('')
const editing = ref<User>()
const fields = ref<Profile>({ nickname: '', phone: null })
const form = ref<FormInstance>()
let latest = 0
async function load(page = filter.page) {
  const index = ++latest
  filter.page = page
  busy.value = true
  error.value = ''
  try {
    const result = await users({ ...filter, keyword: filter.keyword?.trim() || undefined })
    if (index !== latest) return
    if (!result.records.length && result.total && page > 1) return load(1)
    records.value = result.records
    total.value = result.total
  } catch (e) {
    if (index === latest) error.value = messageOf(e)
  } finally { if (index === latest) busy.value = false }
}
onMounted(() => load())
function open(user: User) {
  fields.value = { nickname: user.nickname, phone: user.phone }
  editing.value = user
}
async function patch(id: string, body: UserPatch) {
  saving.value = true
  try {
    await editUser(id, body)
    editing.value = undefined
    ElMessage.success('用户已更新')
    await load()
  } catch (e) { ElMessage.error(messageOf(e)) }
  finally { saving.value = false }
}
async function save() {
  if (!editing.value || saving.value || !await form.value?.validate().catch(() => false)) return
  await patch(editing.value.id, { nickname: fields.value.nickname.trim(), phone: fields.value.phone?.trim() || null })
}
async function toggle(user: User) {
  const disable = user.status === 'ENABLED'
  const action = disable ? '禁用' : '启用'
  const ok = await ElMessageBox.confirm(
    '确认' + action + '账号 ' + user.email + '？' + (disable ? '该用户将退出登录。' : ''),
    action + '账号', { confirmButtonText: action, cancelButtonText: '取消' },
  ).catch(() => false)
  if (ok) await patch(user.id, { status: disable ? 'DISABLED' : 'ENABLED' })
}
</script>
<template>
  <h1>用户管理 <small>共 {{total}} 人</small></h1>
  <section class="list">
    <form class="filters" @submit.prevent="load(1)">
      <el-input v-model="filter.keyword" placeholder="搜索邮箱或昵称" clearable />
      <el-select v-model="filter.status" placeholder="全部状态" clearable aria-label="账号状态">
        <el-option label="已启用" value="ENABLED" />
        <el-option label="已禁用" value="DISABLED" />
      </el-select>
      <el-button type="primary" native-type="submit" :loading="busy">查询</el-button>
      <el-button @click="filter.keyword = ''; filter.status = undefined; load(1)">重置</el-button>
    </form>
    <div v-if="error" role="alert" class="error">{{ error }} <el-button @click="load()">重试</el-button></div>
    <template v-else>
      <el-table :data="records" :empty-text="busy ? '正在加载…' : '没有匹配的用户'">
        <el-table-column prop="email" label="邮箱" min-width="210" />
        <el-table-column prop="nickname" label="昵称" min-width="145" />
        <el-table-column label="手机号" min-width="140">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="108">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'">{{ row.status === 'ENABLED' ? '已启用' : '已禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="136" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="saving || busy" @click="open(row as User)">编辑</el-button>
            <el-button link :type="row.status === 'ENABLED' ? 'danger' : 'primary'" :disabled="saving || busy" @click="toggle(row as User)">
              {{ row.status === 'ENABLED' ? '禁用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="filter.page" v-model:page-size="filter.size"
        :page-sizes="[10, 20, 50]" :total="total" layout="total, sizes, prev, pager, next"
        @change="load" />
    </template>
    <el-dialog :model-value="!!editing" title="编辑用户" width="min(420px,92vw)" destroy-on-close @close="editing = undefined">
      <el-form ref="form" :model="fields" label-position="top" @submit.prevent="save">
        <ProfileFields v-model="fields" />
        <el-button type="primary" native-type="submit" :loading="saving">保存</el-button>
        <el-button @click="editing = undefined">取消</el-button>
      </el-form>
    </el-dialog>
  </section>
</template>
