<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import EmptyState from '../components/EmptyState.vue'
import { get, put } from '../api'
import { relativeTime } from '../format'
import { refreshUnread, state, toast } from '../store'

const route = useRoute()
const router = useRouter()
const messages = ref([])
const tab = ref('all')
const loading = ref(false)
const prefix = computed(() => (state.user?.role === 'RECYCLER' ? '/r' : '/u'))
const unread = computed(() => messages.value.filter(m => !m.isRead).length)
const shown = computed(() => tab.value === 'unread' ? messages.value.filter(m => !m.isRead) : messages.value)

const iconOf = (type) => ({ ORDER: 'truck', MALL: 'gift', SYSTEM: 'bell', POINTS: 'leaf' }[type] || 'bell')

async function load() {
  loading.value = true
  try { messages.value = await get('/messages') } catch (e) { toast(e.message, 'error') } finally { loading.value = false }
}

async function open(message) {
  if (!message.isRead) {
    try {
      await put(`/messages/${message.id}/read`)
      message.isRead = true
      refreshUnread()
    } catch (e) { /* ignore */ }
  }
  if (message.bizType === 'ORDER' && message.bizId) {
    router.push(`${prefix.value}/orders`)
  }
}

async function markAll() {
  try {
    await put('/messages/read-all')
    messages.value.forEach(m => { m.isRead = true })
    state.unread = 0
    toast('已全部标为已读')
  } catch (e) { toast(e.message, 'error') }
}

function onMessage(message) {
  if (!messages.value.some(m => m.id === message.id)) messages.value.unshift(message)
}
function onSocketMessage(event) { onMessage(event.detail) }
onMounted(() => {
  load()
  window.addEventListener('gl-message', onSocketMessage)
})
onUnmounted(() => window.removeEventListener('gl-message', onSocketMessage))
</script>

<template>
  <div class="messages-view">
    <div class="page-title row-title">
      <div><p class="eyebrow">INBOX</p><h2>消息中心</h2><p>订单、积分和系统通知都在这里。</p></div>
      <button class="text-btn" type="button" @click="markAll">全部已读</button>
    </div>

    <div class="segmented compact">
      <button type="button" :class="{ active: tab === 'all' }" @click="tab = 'all'">全部</button>
      <button type="button" :class="{ active: tab === 'unread' }" @click="tab = 'unread'">未读 <span v-if="unread">{{ unread }}</span></button>
    </div>

    <div v-if="loading" class="skeleton-list"><div v-for="i in 4" :key="i" class="skeleton-row" /></div>
    <div v-else-if="shown.length" class="message-list">
      <button v-for="m in shown" :key="m.id" class="message-row" :class="{ unread: !m.isRead }" type="button" @click="open(m)">
        <span class="message-icon" :class="`type-${m.type?.toLowerCase()}`"><Icon :name="iconOf(m.type)" :size="19" /></span>
        <span class="message-main">
          <span class="message-head"><strong>{{ m.title }}</strong><small>{{ relativeTime(m.createdAt) }}</small></span>
          <span class="message-text">{{ m.content }}</span>
        </span>
        <span v-if="!m.isRead" class="unread-dot" />
      </button>
    </div>
    <EmptyState v-else icon="message" :title="tab === 'unread' ? '没有未读消息' : '消息中心很安静'"
                text="有新的订单动态时，我们会第一时间通知你。" />
  </div>
</template>
