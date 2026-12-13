import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Session, User } from '../types'

export const useAuth = defineStore('auth', () => {
  const user = ref<User>()
  const token = ref(sessionStorage.getItem('token'))
  function start(session: Session) {
    user.value = session.user
    token.value = session.token
    sessionStorage.setItem('token', session.token)
    sessionStorage.setItem('role', session.user.role)
  }
  function clear() {
    user.value = undefined
    token.value = null
    sessionStorage.removeItem('token')
    sessionStorage.removeItem('role')
  }
  return { user, token, start, clear }
})
