<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { request,messageOf } from '../utils/request'
const emit=defineEmits<{uploaded:[url:string];busy:[value:boolean]}>()
const loading=ref(false)
async function upload(event:Event){
  const input=event.target as HTMLInputElement
  const file=input.files?.[0]
  input.value=''
  if(!file) return
  if(!['image/jpeg','image/png','image/webp'].includes(file.type)||file.size>5*1024*1024)
    return ElMessage.warning('请选择不超过 5 MiB 的 JPEG、PNG 或 WebP 图片')
  const body=new FormData()
  body.append('file',file)
  loading.value=true
  emit('busy',true)
  try{
    const {url}=await request<{url:string}>('POST','/admin/files/images',body)
    emit('uploaded',url)
  }catch(e){ ElMessage.error(messageOf(e)) }
  finally{ loading.value=false; emit('busy',false) }
}
</script>
<template><label class="upload">{{loading?'上传中…':'选择图片'}}<input hidden type="file" accept="image/jpeg,image/png,image/webp" :disabled="loading" @change="upload"/></label></template>
