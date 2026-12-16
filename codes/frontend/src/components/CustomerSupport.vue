<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import { ElButton, ElDrawer } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { useSupport } from '../stores/support'
import { states } from '../api/order'
import type { Action } from '../api/support'

const open = defineModel<boolean>({ required:true })
const chat = useSupport()
const route = useRoute(), router = useRouter()
const history = ref<HTMLElement>(), input = ref<HTMLTextAreaElement>()
const orderExamples = ['订单状态', '这笔订单多少钱', '什么时候下单的', '现在能做什么']
const examples = ['验证码多久过期', '购物车商品为什么失效', '订单怎么取消', '能查物流吗']
const links:Record<Exclude<Action,'ORDER_DETAIL'>, [string,string]> = {
  LOGIN:['去登录','/login'], CART:['去购物车','/cart'],
  ORDERS:['我的订单','/orders'], GUIDE:['回首页找 AI 导购','/'],
}
function go(action:Action) {
  if (action === 'ORDER_DETAIL') {
    if (chat.selected?.id === route.params.id) open.value = false
    return
  }
  if (!Object.hasOwn(links, action)) return
  open.value = false
  void router.push(links[action][1])
}
function submit(e:KeyboardEvent) {
  if (e.key !== 'Enter' || e.shiftKey || e.isComposing || e.keyCode === 229) return
  e.preventDefault()
  void chat.send()
}
function scroll() {
  const box = history.value
  if (box) box.scrollTop = box.scrollHeight
}
watch(() => chat.busy, async () => { await nextTick(); scroll() })
watch(() => route.path, () => { open.value = false })
</script>

<template>
  <ElDrawer v-model="open" append-to-body modal-class="support-overlay" class="support-panel" title="智能客服"
    size="min(440px, 100vw)" @opened="scroll();input?.focus()">
    <template #header="{titleId,titleClass}">
      <strong :id="titleId" :class="titleClass">智能客服</strong>
      <ElButton text :disabled="!chat.turns.length && !chat.draft" @click="chat.clear()">清空对话</ElButton>
    </template>
    <div v-if="chat.selected" class="current">
      <strong>订单 {{chat.selected.label}}</strong>
      <ElButton link type="primary" @click="chat.leaveOrder()">返回公共客服</ElButton>
    </div>
    <div ref="history" class="conversation" role="log" aria-label="客服对话">
      <section v-if="!chat.turns.length">
        <template v-if="chat.selected">
          <small>本人订单 · 每次提问重新查询</small>
          <h2>想了解这笔订单的什么信息？</h2>
          <p>我可以查询金额、时间和当前可用操作。交易需要你在详情页自行确认。</p>
          <p>关闭窗口或返回公共客服会清空本次咨询。</p>
        </template>
        <template v-else>
          <small>商城帮助 · 离线问答</small>
          <h2>有什么可以帮你？</h2>
          <p>我可以解释账号、购物车和订单规则。查看具体订单，请到「我的订单」选择详情。</p>
          <p>仅在本页保留最近 10 轮，刷新后清空。请勿输入密码、验证码或收货信息。</p>
        </template>
        <button v-for="q in chat.selected ? orderExamples : examples" :key="q" :disabled="chat.busy" @click="chat.send(q)">{{q}}<span aria-hidden="true">›</span></button>
      </section>
      <article v-for="(turn,i) in chat.turns" :key="i">
        <p class="question">{{turn.question.message}}</p>
        <div v-if="turn.reply" class="response">
          <small v-if="turn.reply.order">查询时状态 · {{states[turn.reply.order.status]}}</small>
          <p>{{turn.reply.answer}}</p>
          <small v-for="item in turn.reply.evidence" :key="item.id">依据 · {{item.title}}</small>
          <button v-if="turn.reply.action==='ORDER_DETAIL' && chat.selected && turn.reply.order?.id===chat.selected.id"
            class="link" @click="go('ORDER_DETAIL')">返回订单详情 →</button>
          <button v-else-if="turn.reply.action && turn.reply.action!=='ORDER_DETAIL' && Object.hasOwn(links,turn.reply.action)" class="link"
            @click="go(turn.reply.action)">{{links[turn.reply.action][0]}} →</button>
          <div v-if="i===chat.turns.length-1" class="suggestions">
            <button v-for="q in turn.reply.suggestions" :key="q" :disabled="chat.busy" @click="chat.send(q)">{{q}}</button>
          </div>
        </div>
        <div v-else-if="turn.error" role="alert">{{turn.error}}
          <ElButton v-if="i===chat.turns.length-1" link type="primary" @click="chat.send(undefined,true)">重试</ElButton>
        </div>
        <small v-else>{{chat.selected ? '正在查询订单…' : '正在查找商城规则…'}}</small>
      </article>
    </div>
    <template #footer>
      <div class="editor">
        <textarea ref="input" v-model="chat.draft" rows="2" maxlength="300" aria-label="客服问题"
          :placeholder="chat.selected ? '询问这笔订单' : '输入商城使用问题'" @keydown="submit"></textarea>
        <ElButton v-if="chat.busy" @click="chat.stop()">停止</ElButton>
        <ElButton v-else type="primary" :disabled="!chat.draft.trim()" @click="chat.send()">发送</ElButton>
      </div>
      <small>Enter 发送 · Shift + Enter 换行</small>
    </template>
  </ElDrawer>
</template>

<style scoped>
/* 动画期间聚焦输入框不应让遮罩自身横向滚动。 */
:global(.el-overlay.support-overlay){overflow:clip!important}
:global(.el-drawer.support-panel){height:100dvh;transition-property:transform}
:global(.support-panel .el-drawer__header){padding:14px 16px;margin:0;color:var(--ink)}
:global(.support-panel .el-drawer__body){display:flex;flex-direction:column;padding:0;overflow:hidden}
:global(.support-panel .el-drawer__footer){padding:12px 16px calc(10px + env(safe-area-inset-bottom));text-align:left}
.current{display:flex;justify-content:space-between;align-items:center;padding:8px 16px 12px;font-size:14px;color:var(--ink)}
.conversation{flex:1;min-height:0;overflow:auto;background:#f3f7fe;padding:18px 16px;overflow-wrap:anywhere;line-height:1.7;color:var(--ink)}
h2{font-size:22px;margin:4px 0 12px}
p{margin:0 0 12px;white-space:pre-wrap}
small{display:block;color:#536782;font-size:12px}
section{padding:8px 4px;color:#445775;font-size:14px}
section small,.link{color:var(--blue);font-weight:600}
button:not(.el-button){border:1px solid #d6e1f3;background:white;color:#204d9a;cursor:pointer;border-radius:10px;padding:7px 10px;font:inherit}
section button{width:100%;display:flex;justify-content:space-between;margin-top:10px}
button:not(.el-button):hover{border-color:var(--blue)}
article+article{margin-top:18px}
.question,.response{width:fit-content;border-radius:14px;padding:10px 14px;background:white}
.question{margin-left:auto;max-width:88%;background:var(--blue);color:white;border-bottom-right-radius:3px}
.response{border-top-left-radius:3px;font-size:14px}
.response p{margin-bottom:6px}
.response .link{border:0;padding:6px 0}
.suggestions,.editor{display:flex;align-items:center;gap:8px}
.suggestions{flex-wrap:wrap;font-size:13px;margin-top:6px}
.editor{margin-bottom:5px}
textarea{min-width:0;flex:1;resize:none;font:inherit;border:1px solid #c7d5ec;border-radius:10px;padding:10px;outline-color:var(--blue)}
</style>
