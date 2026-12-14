<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import type {Card} from '../api/product'
import {illustration} from '../utils/showcase'
import ShopIcon from './ShopIcon.vue'
import desk from '../assets/showcase/desk0.webp'

const props=defineProps<{items:Card[]}>()
const index=ref(0), broken=ref(false), noCover=ref(false)
const current=computed(()=>props.items[index.value])
const positions=[
  {name:'耳机',x:17,y:70}, {name:'键盘',x:48,y:78},
  {name:'鼠标',x:78,y:82}, {name:'显示器',x:53,y:30},
]
const points=computed(()=>positions.filter(p=>props.items.some(item=>item.categoryName===p.name && illustration(item.cover))))
const scene=computed(()=>!broken.value && illustration(current.value.cover) && points.value.some(p=>p.name===current.value.categoryName))
function focusProduct(name:string){
  // 同类的第二个推荐也能从同一个热点访问。
  for(let step=1;step<=props.items.length;step++){
    const target=(index.value+step)%props.items.length
    const item=props.items[target]
    if(item.categoryName===name && illustration(item.cover)){index.value=target;break}
  }
}
function move(delta:number){
  index.value=(index.value+delta+props.items.length)%props.items.length
}
watch(index,()=>noCover.value=false)
</script>
<template>
  <section class="desk" aria-label="自习桌推荐轮播" @keydown.left.prevent="move(-1)" @keydown.right.prevent="move(1)">
    <div class="copy">
      <div class="intro"><ShopIcon name="book"/>自习桌精选</div>
      <div aria-live="polite" aria-atomic="true">
        <h2 :title="current.name">{{current.name}}</h2>
        <div class="price">¥{{current.minPrice}} <small>起</small></div>
      </div>
      <router-link :to="'/products/'+current.id">查看商品 <ShopIcon name="next"/></router-link>
      <div v-if="items.length>1" class="controls">
        <button aria-label="上一件" @click="move(-1)"><ShopIcon name="next"/></button>
        <button v-for="(item,i) in items" :key="item.id" :aria-label="'展示'+item.name"
          :aria-pressed="i===index" class="dot" @click="index=i"/>
        <button aria-label="下一件" @click="move(1)"><ShopIcon name="next"/></button>
      </div>
    </div>
    <div class="stage">
      <template v-if="scene">
        <img :src="desk" fetchpriority="high" alt="自习桌上的数码设备" @error="broken=true"/>
        <button v-for="p in points" :key="p.name" class="spot" :aria-label="'切换推荐'+p.name"
          :aria-pressed="current.categoryName===p.name" :title="'查看'+p.name"
          :style="{left:p.x+'%',top:p.y+'%'}" @click="focusProduct(p.name)"/>
      </template>
      <router-link v-else :to="'/products/'+current.id">
        <img v-if="!noCover" :src="current.cover" :alt="current.name" @error="noCover=true"/>
        <span v-else>暂无图片</span>
      </router-link>
    </div>
  </section>
</template>
<style scoped>
.desk{display:grid;grid-template-columns:46% 54%;background:linear-gradient(112deg,#edf5ff,#d1e3f9 58%);border-radius:22px;overflow:hidden;align-items:center;color:var(--ink)}
.copy{padding:6% 4% 5% 14%;position:relative;z-index:1}
.intro,.copy a,.controls,button {display:flex;align-items:center}
.intro{gap:9px;color:#204fae;font-size:16px;font-weight:600}
h2{font-size:clamp(30px,3.7vw,54px);line-height:1.2;letter-spacing:-.03em;margin:18px 0 10px;display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:2;overflow:hidden}
.price{font:600 clamp(22px,2vw,30px)/1.4 'Segoe UI',sans-serif}
small{font:400 14px 'Microsoft YaHei',sans-serif}
.copy a{width:fit-content;gap:12px;border-radius:24px;padding:12px 23px 12px 28px;background:var(--blue);color:white;margin-top:26px;font-size:16px;font-weight:600}
.copy a:hover{background:#1647bd;text-decoration:none}
.copy a svg{width:16px}
.controls{margin-top:clamp(18px,3vw,48px)}
button{cursor:pointer;border:none;justify-content:center;background:transparent;color:var(--ink);padding:0}
.controls button{height:34px;width:34px}
.controls button:first-child,.controls button:last-child{border-radius:50%;background:#ffffffad}
.controls button:first-child{transform:rotate(180deg);margin-right:12px}
.controls button:last-child{margin-left:12px}
.controls svg{width:16px}
.controls .dot{width:24px}
.dot:before{content:'';width:7px;height:7px;background:#99afcc;border-radius:6px}
.dot[aria-pressed=true]:before{width:18px;background:var(--blue)}
.stage{aspect-ratio:1.5;position:relative}
.stage img,.stage a{display:grid;place-items:center;width:100%;height:100%;position:absolute;object-fit:contain}
.stage>img{mask-image:linear-gradient(to right,transparent,#000 8%)}
.stage a img{padding:7%}
.spot{position:absolute;transform:translate(-50%,-50%);width:44px;height:44px}
.spot:before{content:'+';font:500 21px/24px 'Segoe UI',sans-serif;width:25px;height:25px;border-radius:50%;color:#18385f;background:#fffffff5;box-shadow:0 0 0 6px #ffffff55,0 1px 9px #14244644}
.spot[aria-pressed=true]:before,.spot:hover:before{color:white;background:var(--blue);box-shadow:0 0 0 3px white,0 0 0 9px #245bd63b}
@media(prefers-reduced-motion:no-preference){.spot:before{transition:box-shadow .18s,background .18s}}
@media(max-width:950px){
  .copy{padding:5% 3% 5% 10%}
  .copy a{margin-top:12px;font-size:14px;padding:9px 18px}
  h2{margin:8px 0}
  .controls{margin-top:14px}
}
@media(max-width:740px){
  .desk{display:flex;flex-direction:column-reverse;border-radius:16px;background:#e0edfc}
  .stage,.copy{width:100%}
  .stage>img{mask-image:linear-gradient(black 87%,transparent)}
  .copy{padding:0 5% 14px}
  .intro{font-size:13px;gap:5px}
  h2{font-size:23px;margin:6px 0 3px}
  .price{font-size:19px}
  .copy a{position:absolute;right:5%;bottom:12px;padding:9px 15px;gap:4px}
  .controls{margin-top:8px}
  .controls .dot{width:18px} .controls button:first-child{margin-right:6px}
  .controls button:last-child{margin-left:6px}
  .spot:before{font-size:17px;width:20px;height:20px;line-height:19px}
}
</style>
