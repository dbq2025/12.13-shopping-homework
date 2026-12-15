import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { ask, type Context, type Question, type Reference, type AssistantProduct, type Reply } from '../api/assistant'
import { ApiError } from '../utils/request'
import { useAuth } from './auth'

interface Turn { question:Question; reply?:Reply; error?:string }

export const useAssistant = defineStore('assistant', () => {
  const auth = useAuth()
  const turns = ref<Turn[]>([])
  const current = ref<Reference>()
  const draft = ref('')
  const busy = ref(false)
  const context = ref<Context>()
  const selected = ref<AssistantProduct[]>([])
  const currentLabel = ref('')
  let pending:AbortController|undefined
  let generation = 0

  function clear() {
    generation++
    turns.value = []
    draft.value = ''
    context.value = undefined
    selected.value = []
    busy.value = false
  }
  watch(() => auth.token, clear, { flush:'sync' })

  function resetFilters() {
    context.value = undefined
    selected.value = []
    draft.value = ''
  }

  function stop() {
    if (!busy.value) return
    pending?.abort()
    generation++
    busy.value = false
    const turn = turns.value.at(-1)
    if (turn) turn.error = '已停止等待'
  }

  function toggle(item:AssistantProduct) {
    const index = selected.value.findIndex(p=>p.skuId===item.skuId)
    if (index>=0) selected.value.splice(index,1)
    else if (selected.value.length<2) selected.value.push(item)
  }

  async function send(retry = false, quick?:string, compare=false) {
    if (busy.value) return
    const message = quick ?? draft.value.trim()
    if (!retry) {
      if (!message || message.length > 300) return
      turns.value.push({ question:{ message, context:context.value,
        compareReferences:compare ? selected.value.map(p=>({productId:p.id,skuId:p.skuId})) : undefined,
        currentProductId:current.value?.productId, currentSkuId:current.value?.skuId } })
      if (turns.value.length > 10) turns.value.shift()
      if (!quick) draft.value = ''
    }
    const turn = turns.value.at(-1)
    if (!turn || (retry && !turn.error)) return
    const version = generation
    busy.value = true
    turn.error = undefined
    try {
      pending = new AbortController()
      const reply = await ask(turn.question,pending.signal)
      if (version !== generation) return
      turn.reply = reply
      context.value = reply.context
      if (reply.comparison) selected.value = []
    } catch (e) {
      if (version !== generation) return
      const code = e instanceof ApiError ? e.code : 0
      turn.error = code === 42901 ? '咨询太频繁，请稍后再试'
        : code === 50301 ? '商品服务暂时不可用，请稍后重试'
        : code === 40001 ? '请检查输入或清空对话后重试'
        : '暂时无法连接导购，请检查网络后重试'
    } finally {
      if (version === generation) busy.value = false
    }
  }
  return { turns, current, currentLabel, selected, toggle, resetFilters, stop, context, draft, busy, send, clear }
})
