import { reactive, computed } from 'vue'
import { get } from './api'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('gl_user') || 'null')
  } catch (e) {
    return null
  }
}

export const state = reactive({
  token: localStorage.getItem('gl_token') || '',
  user: readUser(),
  unread: 0,
  toast: null,
  socket: null
})

export const isLoggedIn = computed(() => !!state.token && !!state.user)

export const roleHome = {
  USER: '/u/home',
  RECYCLER: '/r/hall',
  ADMIN: '/admin/dashboard'
}

let toastTimer = null
export function toast(message, type = 'success') {
  state.toast = { message, type, id: Date.now() }
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { state.toast = null }, 2800)
}

export function setAuth(token, user) {
  state.token = token
  state.user = user
  localStorage.setItem('gl_token', token)
  localStorage.setItem('gl_user', JSON.stringify(user))
  connectSocket()
  refreshUnread()
}

export function updateUser(user) {
  state.user = { ...state.user, ...user }
  localStorage.setItem('gl_user', JSON.stringify(state.user))
}

let socketClosedByUs = false
let retry = 0
let reconnectTimer = null

export function connectSocket() {
  if (!state.token) return
  if (state.socket && (state.socket.readyState === WebSocket.OPEN || state.socket.readyState === WebSocket.CONNECTING)) return
  socketClosedByUs = false
  const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
  const ws = new WebSocket(`${protocol}://${location.host}/ws?token=${encodeURIComponent(state.token)}`)
  state.socket = ws
  ws.onopen = () => { retry = 0 }
  ws.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      if (data.type === 'MESSAGE' && data.message) {
        state.unread += 1
        toast(data.message.title, 'message')
        window.dispatchEvent(new CustomEvent('gl-message', { detail: data.message }))
      }
    } catch (e) {
      // ignore non-json frames
    }
  }
  ws.onclose = () => {
    state.socket = null
    if (!socketClosedByUs && state.token) {
      const delay = Math.min(1000 * 2 ** retry, 10000)
      retry += 1
      reconnectTimer = setTimeout(connectSocket, delay)
    }
  }
}

export function closeSocket() {
  socketClosedByUs = true
  if (reconnectTimer) clearTimeout(reconnectTimer)
  if (state.socket) {
    state.socket.close()
    state.socket = null
  }
}

export async function refreshUnread() {
  if (!state.token) return
  try {
    const data = await get('/messages/unread-count')
    state.unread = data.count
  } catch (e) {
    // silently ignore
  }
}

export function logout() {
  closeSocket()
  state.token = ''
  state.user = null
  state.unread = 0
  localStorage.removeItem('gl_token')
  localStorage.removeItem('gl_user')
}
