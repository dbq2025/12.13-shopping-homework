<script setup lang="ts">
import { computed, ref, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElDrawer, ElButton, ElInput } from 'element-plus'
import { attrs, scenes } from '../api/assistant'
import { useAssistant } from '../stores/assistant'
import AssistantProductCard from './AssistantProductCard.vue'

const chat = useAssistant()
const route = useRoute()
const open = ref(false)
const historyBox = ref<HTMLElement>()
const input = ref<InstanceType<typeof ElInput>>()
const examples = ['200 元以内的耳机','图书馆学习用的降噪耳机','适合宿舍打游戏的键盘','办公用的静音鼠标']
const chips = computed(() => {
  const c = chat.context
  if (!c) return []
  const items:[string,string][] = []
  if (c.keyword) items.push([c.keyword,'不限名称'])
  if (c.color) items.push([c.color,'不限颜色'])
  if (c.model) items.push([c.model,'不限型号'])
  if (c.minPrice || c.maxPrice) items.push([
    c.minPrice && c.maxPrice ? '¥'+Number(c.minPrice)+'–'+Number(c.maxPrice)
      : c.minPrice ? '≥ ¥'+Number(c.minPrice) : '≤ ¥'+Number(c.maxPrice), '不限预算'])
  for (const a of c.attributes) items.push([attrs[a],'不要求'+attrs[a]])
  if (c.scenario) items.push([scenes[c.scenario],'不限用途'])
  if (c.sort!=='RECOMMENDED') items.push([c.sort==='CHEAP'?'低价优先':'高价优先','默认排序'])
  return items
})
const category = computed(() => chat.turns.flatMap(t=>t.reply?.products ?? [])
  .reverse().find(p=>p.categoryId===chat.context?.categoryId)?.categoryName)
function quick(text:string) {
  if (!route.params.id || chat.current) void chat.send(false,text)
}
function scroll() {
  const box = historyBox.value
  if (box) {
    const last = box.querySelector('article:last-child')
    box.scrollTop = box.scrollHeight
    if (last && last.clientHeight > box.clientHeight)
      box.scrollTop += last.getBoundingClientRect().top-box.getBoundingClientRect().top-12
  }
}
function submit() {
  if (route.params.id && !chat.current) return
  void chat.send()
}
function keydown(e:KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing && e.keyCode !== 229) {
    e.preventDefault()
    submit()
  }
}
watch(() => chat.busy, async () => {
  await nextTick()
  scroll()
})
</script>

<template>
  <button class="guide" @click="open=true"><span aria-hidden="true">✦</span> AI 导购</button>
  <ElDrawer v-model="open" append-to-body class="guide-panel" size="min(460px, 100vw)"
    title="AI 导购助手" @opened="scroll();input?.focus()">
    <template #header="{titleId,titleClass}">
      <strong :id="titleId" :class="titleClass">AI 导购助手</strong>
      <ElButton text :disabled="!chat.turns.length && !chat.draft" @click="chat.clear()">清空对话</ElButton>
    </template>
    <div ref="historyBox" class="history" role="log" aria-label="导购对话">
      <div v-if="!chat.turns.length && !chat.current" class="intro">
        <b>今天想挑点什么？</b>
        <p>说说你的预算和使用场景。选中两款商品，还能比价格和参数。</p>
        <button v-for="q in examples" :key="q" @click="chat.draft=q;input?.focus()">{{ q }}</button>
      </div>
      <article v-for="(turn,i) in chat.turns" :key="i">
        <p class="question">{{ turn.question.message }}</p>
        <template v-if="turn.reply">
          <small>✦ {{ turn.reply.answerMode==='MODEL'?'智能推荐':turn.reply.mode==='MODEL'?'AI 解析':'本地导购' }}</small>
          <div class="answer">{{ turn.reply.answer }}</div>
          <div v-if="turn.reply.comparison" class="table-wrap">
            <table aria-label="商品对比">
              <thead><tr><th>对比项</th><th v-for="p in turn.reply.products" :key="p.skuId">{{ p.name }}</th></tr></thead>
              <tbody><tr v-for="row in turn.reply.comparison.rows" :key="row[0]">
                <td v-for="(value,n) in row" :key="n">{{ value }}</td>
              </tr></tbody>
            </table>
          </div>
          <AssistantProductCard v-for="item in turn.reply.products" :key="item.skuId" :item="item"
            :selected="chat.selected.some(p=>p.skuId===item.skuId)" :disabled="chat.selected.length===2"
            @toggle="chat.toggle(item)" @choose="open=false"/>
          <div v-if="i===chat.turns.length-1 && turn.reply.suggestions.length" class="actions">
            <button v-for="q in turn.reply.suggestions" :key="q" @click="quick(q)">{{ q }}</button>
          </div>
        </template>
        <div v-else-if="turn.error" role="alert">{{ turn.error }}
          <ElButton v-if="i===chat.turns.length-1" link type="primary" @click="chat.send(true)">重试</ElButton>
        </div>
        <small v-else>正在查询商品…</small>
      </article>
    </div>
    <template #footer>
      <div v-if="chat.current" class="current">
        <strong>{{ chat.currentLabel }}</strong>
        <div class="actions">
          <button v-for="q in ['这款多少钱？','这款还有白色吗？','这款有什么参数？']" :key="q" :disabled="chat.busy" @click="quick(q)">{{ q }}</button>
        </div>
      </div>
      <div v-if="chat.selected.length" class="tray">
        <button v-for="p in chat.selected" :key="p.skuId" @click="chat.toggle(p)">{{ p.name }} {{ p.color }} ×</button>
        <ElButton size="small" type="primary" :disabled="chat.selected.length!==2 || chat.busy" @click="chat.send(false,'对比选中的两款',true)">对比 {{ chat.selected.length }}/2</ElButton>
      </div>
      <div v-if="category || chips.length" class="actions filters" aria-label="筛选条件">
        <button v-if="category" :disabled="chat.busy" title="重选品类，清除当前筛选" @click="chat.resetFilters()">{{ category }} ×</button>
        <button v-for="[label,action] in chips" :key="action" :disabled="chat.busy" @click="quick(action)">{{ label }} ×</button>
      </div>
      <div class="compose" @keydown="keydown">
        <ElInput ref="input" v-model="chat.draft" type="textarea" :autosize="{minRows:2,maxRows:4}"
          maxlength="300" show-word-limit resize="none" aria-label="选购需求" placeholder="输入你的选购需求…"/>
        <ElButton v-if="chat.busy" @click="chat.stop">停止</ElButton>
        <ElButton v-else type="primary" :disabled="!chat.draft.trim() || (!!route.params.id && !chat.current)" @click="submit">发送</ElButton>
      </div>
      <small v-if="route.params.id && !chat.current">等待商品规格加载，失败时请重试详情页。</small>
      <small>问题可能发送至第三方模型，请勿输入个人隐私信息。</small>
    </template>
  </ElDrawer>
</template>

<style scoped>
button{cursor:pointer;font:inherit}
.guide{position:fixed;bottom:calc(24px + env(safe-area-inset-bottom));right:24px;z-index:80;border:0;border-radius:30px;background:linear-gradient(120deg,#173b94,#376bea);color:white;padding:10px 18px;box-shadow:0 6px 22px #143e9738;font-weight:bold}
.guide span{font-size:19px;vertical-align:middle}
:global(.el-drawer.guide-panel){height:100dvh}
:global(.guide-panel .el-drawer__header){margin:0;padding:14px 18px;color:var(--ink)}
:global(.guide-panel .el-drawer__body){padding:0;overflow:hidden;background:#f3f7fe}
:global(.guide-panel .el-drawer__footer){padding:14px 16px calc(10px + env(safe-area-inset-bottom));text-align:left;max-height:55dvh;overflow:auto}
.actions,.tray{display:flex;flex-wrap:wrap;align-items:center;gap:6px;margin:9px 0;font-size:13px}
.tray{border-bottom:1px solid #dfe8f7;padding-bottom:8px}
.actions button,.tray button:not(.el-button){border:1px solid #ccdaf2;background:white;color:#204d9a;border-radius:7px;padding:6px 9px}
.actions button:hover,.actions button:focus-visible{border-color:var(--blue)}
.actions button:disabled{opacity:.6}
.filters button{background:#edf4ff;border:0}
.current{font-size:13px;color:#294d79}
.table-wrap{max-width:100%;overflow:auto;margin-top:8px;border-radius:10px}
table{border-collapse:collapse;background:white;font-size:13px;min-width:310px;width:100%;font-variant-numeric:tabular-nums}
th,td{padding:9px;text-align:left;vertical-align:top;border-bottom:1px solid #e0e9f7}
th{background:#173b78;color:white;font-weight:500}
td:first-child{color:#485e7c;white-space:nowrap}
td:nth-child(2){background:#f7faff}
.answer{line-height:1.7;font-size:14px}
.history{height:100%;overflow:auto;overscroll-behavior:contain;padding:18px;overflow-wrap:anywhere}
.intro{padding:24px 2px;color:#455b7d}
.intro b{font-size:21px;color:var(--ink)}
.intro button{display:block;margin:10px 0;background:white;color:var(--blue);border:1px solid #ccdafa;padding:8px 14px;border-radius:20px}
article+article{margin-top:24px}
.question,.answer{padding:11px 14px;border-radius:15px;white-space:pre-wrap}
.question{width:fit-content;max-width:88%;margin:0 0 14px auto;color:white;background:var(--blue);border-bottom-right-radius:3px}
.answer{margin-top:5px;background:white;border-top-left-radius:3px}
small{display:block;color:#526889;font-size:12px}
.compose{display:flex;gap:10px;align-items:center;margin-bottom:8px}
@media(max-width:600px){.guide{right:12px;bottom:calc(12px + env(safe-area-inset-bottom));padding:7px 13px}}
</style>
