<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElDrawer, ElButton, ElInput } from 'element-plus'
import { useAssistant } from '../stores/assistant'
import AssistantProductCard from './AssistantProductCard.vue'

const chat = useAssistant()
const route = useRoute()
const open = ref(false)
const historyBox = ref<HTMLElement>()
const input = ref<InstanceType<typeof ElInput>>()
const examples = ['200 元以内的耳机','推荐一款键盘','看看黑色的鼠标']
function scroll() {
  const box = historyBox.value
  if (box) box.scrollTop = box.scrollHeight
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
  <ElDrawer v-model="open" append-to-body class="guide-panel" size="min(428px, 100vw)"
    title="AI 导购助手" @opened="scroll();input?.focus()">
    <template #header="{titleId,titleClass}">
      <strong :id="titleId" :class="titleClass">AI 导购助手</strong>
      <ElButton text :disabled="!chat.turns.length && !chat.draft" @click="chat.clear()">清空对话</ElButton>
    </template>
    <div ref="historyBox" class="history" role="log" aria-label="导购对话">
      <div v-if="!chat.turns.length" class="intro">
        <b>想找什么数码好物？</b>
        <p>告诉我预算和偏好，我会查找商城在售商品。也可以在详情页问我当前规格。</p>
        <button v-for="q in examples" :key="q" @click="chat.draft=q;input?.focus()">{{ q }}</button>
      </div>
      <article v-for="(turn,i) in chat.turns" :key="i">
        <p class="question">{{ turn.question.message }}</p>
        <template v-if="turn.reply">
          <small>✦ {{ turn.reply.mode==='MODEL'?'AI 解析':'本地导购' }}</small>
          <div class="answer">{{ turn.reply.answer }}</div>
          <AssistantProductCard v-for="item in turn.reply.products" :key="item.skuId" :item="item" @choose="open=false"/>
        </template>
        <div v-else-if="turn.error" role="alert">{{ turn.error }}
          <ElButton v-if="i===chat.turns.length-1" link type="primary" @click="chat.send(true)">重试</ElButton>
        </div>
        <small v-else>正在查询商品…</small>
      </article>
    </div>
    <template #footer>
      <div class="compose" @keydown="keydown">
        <ElInput ref="input" v-model="chat.draft" type="textarea" :autosize="{minRows:2,maxRows:4}"
          maxlength="300" show-word-limit resize="none" aria-label="选购需求" placeholder="输入你的选购需求…"/>
        <ElButton type="primary" :loading="chat.busy" :disabled="!chat.draft.trim() || (!!route.params.id && !chat.current)" @click="submit">发送</ElButton>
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
:global(.guide-panel .el-drawer__footer){padding:14px 16px calc(10px + env(safe-area-inset-bottom));text-align:left}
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
