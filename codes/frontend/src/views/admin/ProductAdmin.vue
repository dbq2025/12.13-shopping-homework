<script setup lang="ts">
import { ref,onMounted } from 'vue'
import { ElMessage,ElMessageBox,ElTable,ElTableColumn,ElPagination,ElDialog,ElButton,ElSelect,ElOption,ElInput,ElCheckbox,ElSwitch } from 'element-plus'
import ProductImage from '../../components/ProductImage.vue'
import ProductFilter from '../../components/ProductFilter.vue'
import ImageUpload from '../../components/ImageUpload.vue'
import SkuEditor from '../../components/SkuEditor.vue'
import { categories,product,products,pricePattern,money,type Category,type Product,type Card,type Sale } from '../../api/product'
import { request,messageOf } from '../../utils/request'
const path='/admin/products'
const rows=ref<Card[]>([]), selected=ref<Card[]>([]), options=ref<Category[]>([])
const total=ref(0), page=ref(1), busy=ref(false), uploads=ref(0)
const form=ref<Product>(), editing=ref('')
let filter={}, sequence=0
async function load(n=1){
  const current=++sequence
  busy.value=true
  try{
    const data=await products({...filter,page:n,size:10},true)
    if(sequence!==current) return
    if(!data.records.length && n>1) return await load(n-1)
    rows.value=data.records
    selected.value=[]
    total.value=data.total
    page.value=n
  }catch(e){ ElMessage.error(messageOf(e)) }finally{ if(current===sequence) busy.value=false }
}
onMounted(()=>load())
async function edit(id=''){
  try{
    options.value=await categories()
    if(!options.value.length) return ElMessage.warning('请先创建分类')
    const {name,categoryId,description,cover,images,recommended,status,skus}:Product=id?await product(id,true):{
      name:'',categoryId:'',description:'',cover:'',images:[],recommended:false,status:'OFF_SALE',
      skus:[{color:'',model:'',price:'',stock:0}]
    }
    editing.value=id
    form.value={name,categoryId,description,cover,images,recommended,status,skus}
  }catch(e){ ElMessage.error(messageOf(e)) }
}
async function save(){
  const f=form.value
  if(!f||busy.value||uploads.value) return
  if(!f.name.trim()||!f.categoryId||!f.cover||!f.description.trim()) return ElMessage.warning('请补齐商品名称、分类、封面及描述')
  if(!f.skus.length||f.skus.some(s=>!s.color||!s.model||!pricePattern.test(s.price)||Number(s.price)<=0||!Number.isInteger(s.stock)||s.stock<0))
    return ElMessage.warning('请填写颜色、型号、正数单价（最多两位小数）及非负整数库存')
  if(new Set(f.skus.map(s=>JSON.stringify([s.color,s.model]))).size!==f.skus.length) return ElMessage.warning('颜色和型号组合重复')
  const id=editing.value
  busy.value=true
  try{
    await request(id?'PUT':'POST',id?path+'/'+id:path,{...f,skus:f.skus.map(s=>({...s,price:money(s.price)}))})
    form.value=undefined
    ElMessage.success('商品已保存')
    await load(id?page.value:1)
  }catch(e){ElMessage.error(messageOf(e))}finally{busy.value=false}
}
async function change(items:{id:string;name:string}[],status?:Sale){
  if(!items.length) return
  const action=!status?'删除':status==='ON_SALE'?'上架':'下架'
  if(!await ElMessageBox.confirm('确认'+action+(items.length===1?'「'+items[0].name+'」':items.length+' 件商品')+'？').catch(()=>false)) return
  try{
    if(status){
      const result=await request<{updated:number}>('PATCH',path+'/status',{ids:items.map(i=>i.id),status})
      ElMessage.success('已更新 '+result.updated+' 件商品')
    }else await request('DELETE',path+'/'+items[0].id)
    await load(page.value)
  }catch(e){ ElMessage.error(messageOf(e)) }
}
</script>
<template>
<h1>商品管理 <small>共 {{total}} 件</small></h1>
<section class="list">
<ProductFilter admin @search="filter=$event;load()"/>
<div class="filters batch">
<span>已选 {{selected.length}} 件</span>
<ElButton type="primary" @click="edit()">新增商品</ElButton>
<ElButton :disabled="!selected.length" @click="change(selected,'ON_SALE')">批量上架</ElButton>
<ElButton :disabled="!selected.length" @click="change(selected,'OFF_SALE')">批量下架</ElButton>
<span v-if="busy">处理中…</span>
</div>
<ElTable :data="rows" @selection-change="selected=$event">
<ElTableColumn type="selection" width="46"/>
<ElTableColumn label="商品" min-width="215"><template #default="{row}"><div class="product-name"><ProductImage class="thumb" :cover="row.cover" alt=""/> {{row.name}}</div></template></ElTableColumn>
<ElTableColumn label="分类" prop="categoryName" min-width="100"/>
<ElTableColumn label="最低价（元）" prop="minPrice" width="120"/>
<ElTableColumn label="状态" width="108"><template #default="{row}"><span class="sale" :class="{available:row.status==='ON_SALE'}">{{row.status==='ON_SALE'?'已上架':'已下架'}}</span></template></ElTableColumn>
<ElTableColumn label="操作" width="190"><template #default="{row}">
<ElButton link type="primary" @click="edit(row.id)">编辑</ElButton>
<ElButton link @click="change([{id:row.id,name:row.name}],row.status==='ON_SALE'?'OFF_SALE':'ON_SALE')">{{row.status==='ON_SALE'?'下架':'上架'}}</ElButton>
<ElButton link type="danger" @click="change([{id:row.id,name:row.name}])">删除</ElButton>
</template></ElTableColumn>
</ElTable>
<ElPagination :page-size="10" :current-page="page" :total="total" layout="total,prev,pager,next" @current-change="load"/>
<ElDialog :model-value="!!form" :title="editing?'编辑商品':'新增商品'" width="min(840px,95%)" top="5vh" :before-close="()=>{if(!uploads&&!busy) form=undefined}">
<div v-if="form" class="editor">
<h3>基本信息</h3>
<div class="filters">
<ElInput v-model.trim="form.name" placeholder="商品名称"/>
<ElSelect v-model="form.categoryId" placeholder="商品分类"><ElOption v-for="c in options" :key="c.id" :value="c.id" :label="c.name"/></ElSelect>
<ElCheckbox v-model="form.recommended">首页推荐</ElCheckbox>
<ElSwitch v-model="form.status" active-value="ON_SALE" inactive-value="OFF_SALE" active-text="上架"/>
</div>
<ElInput type="textarea" v-model="form.description" placeholder="商品描述"/>
<h3>商品图片</h3>
<p>封面 <img v-if="form.cover" :src="form.cover" class="thumb"/>
<ImageUpload @busy="uploads+=$event?1:-1" @uploaded="form.cover=$event"/>　JPEG / PNG / WebP，单张 ≤ 5 MiB</p>
<div>详情图 <span v-for="(url,i) in form.images" :key="i"><img :src="url" class="thumb"/><ElButton link @click="form.images.splice(i,1)">移除</ElButton></span>
<ImageUpload @busy="uploads+=$event?1:-1" @uploaded="form.images.push($event)"/></div>
<h3>规格与库存</h3>
<SkuEditor v-model="form.skus"/>
</div>
<template #footer><ElButton :disabled="!!uploads" :loading="busy" type="primary" @click="save">保存商品</ElButton></template>
</ElDialog>
</section>
</template>
