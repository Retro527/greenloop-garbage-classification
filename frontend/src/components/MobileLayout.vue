<script setup>
import { computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import Icon from './Icon.vue'
import { state, refreshUnread } from '../store'

const route = useRoute()

const role = computed(() => state.user?.role || 'USER')
const initial = computed(() => (state.user?.nickname || '绿').slice(0, 1))
const prefix = computed(() => (role.value === 'RECYCLER' ? '/r' : '/u'))
const home = computed(() => (role.value === 'RECYCLER' ? '/r/hall' : '/u/home'))
const messagePath = computed(() => `${prefix.value}/messages`)
const profilePath = computed(() => `${prefix.value}/profile`)

const navs = computed(() => role.value === 'RECYCLER'
  ? [
      { to: '/r/hall', label: '大厅', icon: 'recycle', match: '/r/hall' },
      { to: '/r/orders', label: '订单', icon: 'clipboard', match: '/r/orders' },
      { to: '/r/messages', label: '消息', icon: 'message', match: '/r/messages', badge: true },
      { to: '/r/profile', label: '我的', icon: 'user', match: '/r/profile' }
    ]
  : [
      { to: '/u/home', label: '首页', icon: 'home', match: '/u/home' },
      { to: '/u/order/new', label: '预约', icon: 'calendar', match: '/u/order/new' },
      { to: '/u/orders', label: '订单', icon: 'clipboard', match: '/u/orders' },
      { to: '/u/mall', label: '商城', icon: 'gift', match: '/u/mall' },
      { to: '/u/profile', label: '我的', icon: 'user', match: '/u/profile' }
    ])

function active(item) {
  if (item.match === '/u/orders') return route.path.startsWith('/u/orders')
  return route.path === item.match
}

function onMessage() { refreshUnread() }
onMounted(() => {
  refreshUnread()
  window.addEventListener('gl-message', onMessage)
})
onUnmounted(() => window.removeEventListener('gl-message', onMessage))
</script>

<template>
  <div class="mobile-shell">
    <header class="topbar">
      <router-link :to="home" class="brand-mini">
        <span class="brand-mark"><Icon name="leaf" :size="18" /></span>
        <span class="brand-text">绿循<small>{{ role === 'RECYCLER' ? '回收员端' : '居民端' }}</small></span>
      </router-link>
      <div class="topbar-actions">
        <router-link :to="messagePath" class="icon-btn" aria-label="消息">
          <Icon name="bell" :size="21" />
          <span v-if="state.unread > 0" class="dot-badge">{{ state.unread > 99 ? '99+' : state.unread }}</span>
        </router-link>
        <router-link :to="profilePath" class="avatar" :title="state.user?.nickname">{{ initial }}</router-link>
      </div>
    </header>

    <main class="page">
      <router-view />
    </main>

    <nav class="bottom-nav">
      <router-link v-for="item in navs" :key="item.to" :to="item.to" class="nav-item"
                   :class="{ active: active(item) }">
        <span class="nav-icon">
          <Icon :name="item.icon" :size="21" />
          <span v-if="item.badge && state.unread > 0" class="dot-badge">{{ state.unread > 99 ? '99+' : state.unread }}</span>
        </span>
        <span>{{ item.label }}</span>
      </router-link>
    </nav>
  </div>
</template>
