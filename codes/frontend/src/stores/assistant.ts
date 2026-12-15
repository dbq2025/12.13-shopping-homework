import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { ask, type Context, type Question, type Reference, type Reply } from '../api/assistant'
import { ApiError } from '../utils/request'
import { useAuth } from './auth'

interface Turn { question:Question; reply?:Reply; error?:string }

export const useAssistant = defineStore('assistant', () => {
  const auth = useAuth()
  const turns = ref<Turn[]>([])
  const current = ref<Reference>()
  const draft = ref('')
  const busy = ref(false)
  let context:Context|undefined
  let generation = 0

  function clear() {
    generation++
    turns.value = []
    draft.value = ''
    context = undefined
    busy.value = false
  }
  watch(() => auth.token, clear, { flush:'sync' })

  async function send(retry = false) {
    if (busy.value) return
    const message = draft.value.trim()
    if (!retry) {
      if (!message || message.length > 300) return
      turns.value.push({ question:{ message, context,
        currentProductId:current.value?.productId, currentSkuId:current.value?.skuId } })
      if (turns.value.length > 10) turns.value.shift()
      draft.value = ''
    }
    const turn = turns.value.at(-1)
    if (!turn || (retry && !turn.error)) return
    const version = generation
    busy.value = true
    turn.error = undefined
    try {
      const reply = await ask(turn.question)
      if (version !== generation) return
      turn.reply = reply
      context = reply.context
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
  return { turns, current, draft, busy, send, clear }
})
