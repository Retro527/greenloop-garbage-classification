<script setup>
import { onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { connectSocket, logout, state } from './store'

const router = useRouter()
let handling = false

function onUnauthorized() {
  if (handling) return
  handling = true
  const prefix = location.pathname.split('/')[1]
  const login = ['r', 'admin'].includes(prefix) ? `/${prefix}/login` : '/u/login'
  logout()
  router.push(login)
  setTimeout(() => { handling = false }, 800)
}

onMounted(() => {
  if (state.token) connectSocket()
  window.addEventListener('gl-unauthorized', onUnauthorized)
})
onUnmounted(() => window.removeEventListener('gl-unauthorized', onUnauthorized))
</script>

<template>
  <router-view />
  <Transition name="toast">
    <div v-if="state.toast" :key="state.toast.id" class="toast"
         :class="`toast-${state.toast.type}`" role="status">
      <span class="toast-dot" />
      {{ state.toast.message }}
    </div>
  </Transition>
</template>
