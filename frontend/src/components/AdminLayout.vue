<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from './Icon.vue'
import { logout, state, toast } from '../store'

const route = useRoute()
const router = useRouter()
const title = computed(() => route.meta.title || '管理后台')
const initial = computed(() => (state.user?.nickname || '管').slice(0, 1))

const navs = [
  { to: '/admin/dashboard', label: '数据看板', icon: 'dashboard' },
  { to: '/admin/items', label: '分类知识库', icon: 'leaf' },
  { to: '/admin/orders', label: '回收订单', icon: 'clipboard' },
  { to: '/admin/users', label: '用户管理', icon: 'users' },
  { to: '/admin/products', label: '积分商品', icon: 'gift' }
]

function doLogout() {
  logout()
  toast('已退出登录', 'success')
  router.push('/admin/login')
}
</script>

<template>
  <div class="admin-shell">
    <aside class="sidebar">
      <div class="sidebar-brand">
        <span class="brand-mark large"><Icon name="leaf" :size="22" /></span>
        <div><strong>绿循</strong><small>GreenLoop Admin</small></div>
      </div>
      <nav class="sidebar-nav">
        <router-link v-for="n in navs" :key="n.to" :to="n.to" class="sidebar-link">
          <Icon :name="n.icon" :size="19" />
          <span>{{ n.label }}</span>
        </router-link>
      </nav>
      <div class="sidebar-foot">
        <div class="sidebar-user">
          <span class="avatar avatar-dark">{{ initial }}</span>
          <div><strong>{{ state.user?.nickname }}</strong><small>管理员</small></div>
        </div>
        <button class="sidebar-logout" type="button" @click="doLogout">
          <Icon name="logout" :size="17" /> 退出
        </button>
      </div>
    </aside>

    <main class="admin-main">
      <header class="admin-topbar">
        <div>
          <p class="eyebrow">GreenLoop · 运营后台</p>
          <h1>{{ title }}</h1>
        </div>
        <div class="admin-top-actions">
          <router-link to="/u/home" class="btn btn-ghost btn-sm" target="_blank">查看居民端</router-link>
          <span class="online-pill"><i /> 系统运行中</span>
        </div>
      </header>
      <router-view />
    </main>
  </div>
</template>
