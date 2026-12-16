import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { ask, askOrder, type Question, type Reply } from '../api/support'
import { useAuth } from './auth'
import { messageOf } from '../utils/request'

interface Turn { question:Question; reply?:Reply; error?:string }

export const useSupport = defineStore('support', () => {
  const auth = useAuth()
  const open = ref(false)
  const selected = ref<{id:string; label:string}>()
  const turns = ref<Turn[]>([])
  const draft = ref('')
  const busy = ref(false)
  let topicId:string|undefined
  let pending:AbortController|undefined

  function stop() {
    if (!pending) return
    pending.abort()
    pending = undefined
    busy.value = false
    const last = turns.value.at(-1)
    if (last) last.error = '已停止等待'
  }

  function clear() {
    stop()
    turns.value = []
    draft.value = ''
    topicId = undefined
  }
  function leaveOrder() {
    if (selected.value) clear()
    selected.value = undefined
  }
  function consult(id:string, number:string) {
    if (auth.user?.role !== 'USER') return
    clear()
    selected.value = {id, label:'•••• ' + number.slice(-4)}
    open.value = true
  }
  watch(open, visible => { if (!visible) leaveOrder() }, {flush:'sync'})
  watch(() => auth.token, () => {
    if (selected.value) open.value = false
    clear()
  }, { flush:'sync' })

  async function send(quick?:string, retry=false) {
    if (busy.value) return
    if (!retry) {
      const message = (quick ?? draft.value).trim()
      if (!message || [...message].length > 300) return
      turns.value.push({ question:{ message, topicId } })
      if (turns.value.length > 10) turns.value.shift()
      if (!quick) draft.value = ''
    }
    const turn = turns.value.at(-1)
    if (!turn || (retry && !turn.error)) return
    const current = new AbortController()
    pending = current
    busy.value = true
    turn.error = undefined
    // 控制器对象同时标识本次请求，旧响应和 finally 都不能更新新一轮。
    try {
      const order = selected.value
      const reply = order ? await askOrder(order.id, turn.question.message, current.signal)
                          : await ask(turn.question, current.signal)
      if (pending !== current) return
      turn.reply = reply
      topicId = reply.topicId ?? undefined
    } catch (e) {
      if (pending === current) turn.error = messageOf(e)
    } finally {
      if (pending === current) {
        pending = undefined
        busy.value = false
      }
    }
  }
  return { open, selected, leaveOrder, consult, turns, draft, busy, send, stop, clear }
})
