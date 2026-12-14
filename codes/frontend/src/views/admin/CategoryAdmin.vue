<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElInput, ElInputNumber, ElButton, ElDialog, ElMessage, ElMessageBox, ElPagination, ElTable, ElTableColumn } from 'element-plus'
import type { Category } from '../../api/product'
import type { Page } from '../../types'
import { request, messageOf } from '../../utils/request'
const path='/admin/categories'
const rows=ref<Category[]>([]), keyword=ref(''), page=ref(1), total=ref(0)
const form=ref<Category>(), busy=ref(false)
async function load(n=1){
  busy.value=true
  try {
    const data=await request<Page<Category>>('GET',path,{page:n,size:10,keyword:keyword.value.trim()||undefined})
    if(!data.records.length && n>1) return await load(n-1)
    rows.value=data.records
    total.value=data.total
    page.value=n
  } catch(e){ ElMessage.error(messageOf(e)) } finally { busy.value=false }
}
onMounted(()=>load())
async function edit(id?:string){
  try { form.value=id?await request<Category>('GET',path+'/'+id):{id:'',name:'',sort:0} }
  catch(e){ ElMessage.error(messageOf(e)) }
}
async function save(){
  if(!form.value) return
  const {id,name,sort}=form.value
  if(!name.trim()||!Number.isInteger(sort)) return ElMessage.warning('请输入分类名称和整数排序')
  busy.value=true
  try{
    await request(id?'PUT':'POST',id?path+'/'+id:path,{name:name.trim(),sort})
    form.value=undefined
    await load(id?page.value:1)
  }catch(e){ ElMessage.error(messageOf(e)) }finally{ busy.value=false }
}
async function remove(id:string,name:string){
  if(!await ElMessageBox.confirm('删除分类「'+name+'」？').catch(()=>false)) return
  try{ await request('DELETE',path+'/'+id); await load(page.value) }
  catch(e){ ElMessage.error(messageOf(e)) }
}
</script>
<template>
<h1>分类管理 <small>共 {{total}} 类</small></h1>
<section class="list">
<form class="filters" @submit.prevent="load()">
<ElInput v-model="keyword" clearable placeholder="分类名称"/>
<ElButton native-type="submit" :loading="busy">查询</ElButton>
<ElButton type="primary" @click="edit()">新增分类</ElButton>
</form>
<ElTable :data="rows"><ElTableColumn prop="name" label="分类名称"/><ElTableColumn prop="sort" label="排序值"/>
<ElTableColumn label="操作" width="160"><template #default="{row}">
<ElButton link type="primary" @click="edit(row.id)">编辑</ElButton>
<ElButton link type="danger" @click="remove(row.id,row.name)">删除</ElButton>
</template></ElTableColumn></ElTable>
<ElPagination :page-size="10" :current-page="page" :total="total" layout="total,prev,pager,next" @current-change="load"/>
<ElDialog :model-value="!!form" width="min(420px,94%)" :title="form?.id?'编辑分类':'新增分类'" @close="form=undefined">
<div v-if="form">分类名称<ElInput v-model="form.name"/><p>排序值 <ElInputNumber v-model="form.sort" :precision="0"/></p>
<ElButton type="primary" :loading="busy" @click="save">保存</ElButton></div>
</ElDialog>
</section>
</template>
