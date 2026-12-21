<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import { post } from '../api'
import { roleHome, setAuth, toast } from '../store'

const route = useRoute()
const router = useRouter()
const roleKey = computed(() => route.path.split('/')[1] || 'u')
const role = computed(() => ({ u: 'USER', r: 'RECYCLER', admin: 'ADMIN' }[roleKey.value] || 'USER'))
const roleLabel = computed(() => ({ USER: '居民', RECYCLER: '回收员', ADMIN: '管理员' }[role.value]))
const mode = ref('login')
const loading = ref(false)
const form = reactive({ username: '', password: '', nickname: '', phone: '' })

const demos = {
  USER: { username: 'user', password: 'user123', label: '居民演示账号' },
  RECYCLER: { username: 'recycler', password: 'recycler123', label: '回收员演示账号' },
  ADMIN: { username: 'admin', password: 'admin123', label: '管理员演示账号' }
}

watch(roleKey, () => {
  mode.value = 'login'
  form.username = ''
  form.password = ''
  form.nickname = ''
  form.phone = ''
})

function switchRole(key) {
  if (key === roleKey.value) return
  router.push(`/${key}/login`)
}

function fillDemo() {
  form.username = demos[role.value].username
  form.password = demos[role.value].password
}

async function submit() {
  if (!form.username || !form.password) {
    toast('请输入用户名和密码', 'error')
    return
  }
  loading.value = true
  try {
    const data = mode.value === 'login'
      ? await post('/auth/login', { username: form.username, password: form.password })
      : await post('/auth/register', {
          username: form.username,
          password: form.password,
          nickname: form.nickname || form.username,
          phone: form.phone,
          role: role.value === 'ADMIN' ? 'USER' : role.value
        })
    setAuth(data.token, data.user)
    toast(mode.value === 'login' ? `欢迎回来，${data.user.nickname}` : '注册成功，开始你的绿色之旅')
    router.push(roleHome[data.user.role] || '/u/home')
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <section class="auth-brand">
      <div class="auth-brand-glow" />
      <div class="auth-brand-top">
        <span class="brand-mark large"><Icon name="leaf" :size="24" /></span>
        <div class="brand-word">绿循 <span>GreenLoop</span></div>
      </div>

      <div class="auth-brand-main">
        <p class="eyebrow light">GARBAGE SORTING · RECYCLING</p>
        <h1>让每一次分类<br /><em>都有回响</em></h1>
        <p class="auth-sub">查分类、约回收、赚积分。让居民、回收员和管理员，在同一套系统里完成一次绿色的闭环。</p>

        <div class="auth-feature-row">
          <div><strong>3</strong><span>端协同</span></div>
          <div><strong>15</strong><span>张数据表</span></div>
          <div><strong>1s</strong><span>实时通知</span></div>
        </div>

        <div class="float-card">
          <div class="float-card-top">
            <span class="float-icon"><Icon name="truck" :size="18" /></span>
            <span class="badge badge-blue"><i class="badge-dot" /> 已接单</span>
          </div>
          <strong>王师傅将在 14:00–18:00 上门</strong>
          <p>纸箱 2.0kg · 塑料瓶 1.2kg</p>
          <div class="float-progress"><span /></div>
          <div class="float-card-foot"><span>订单 R20261030001</span><span>预计 +31 积分</span></div>
        </div>
      </div>

      <div class="auth-brand-foot">
        <span>课程大作业 · 基于 Spring Boot 的垃圾分类与回收多端系统</span>
        <span>v1.0</span>
      </div>
    </section>

    <section class="auth-panel">
      <div class="auth-form-wrap">
        <div class="mobile-brand">
          <span class="brand-mark"><Icon name="leaf" :size="18" /></span>
          <strong>绿循 GreenLoop</strong>
        </div>
        <p class="eyebrow">{{ roleLabel }}端 · {{ mode === 'login' ? 'SIGN IN' : 'JOIN US' }}</p>
        <h2>{{ mode === 'login' ? '欢迎回来' : '创建你的绿循账号' }}</h2>
        <p class="auth-hint">{{ mode === 'login' ? '登录后继续你的绿色行动。' : '注册居民或回收员账号，开始使用。' }}</p>

        <div class="role-tabs">
          <button type="button" :class="{ active: roleKey === 'u' }" @click="switchRole('u')">
            <Icon name="user" :size="16" /> 居民
          </button>
          <button type="button" :class="{ active: roleKey === 'r' }" @click="switchRole('r')">
            <Icon name="truck" :size="16" /> 回收员
          </button>
          <button type="button" :class="{ active: roleKey === 'admin' }" @click="switchRole('admin')">
            <Icon name="settings" :size="16" /> 管理员
          </button>
        </div>

        <div v-if="role !== 'ADMIN'" class="segmented">
          <button type="button" :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</button>
          <button type="button" :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</button>
        </div>

        <form class="auth-form" @submit.prevent="submit">
          <label class="field">
            <span>用户名</span>
            <input v-model.trim="form.username" autocomplete="username" placeholder="请输入用户名" maxlength="20" />
          </label>
          <label v-if="mode === 'register'" class="field">
            <span>昵称</span>
            <input v-model.trim="form.nickname" placeholder="怎么称呼你" maxlength="20" />
          </label>
          <label v-if="mode === 'register'" class="field">
            <span>手机号（选填）</span>
            <input v-model.trim="form.phone" placeholder="用于接收回收通知" maxlength="20" />
          </label>
          <label class="field">
            <span>密码</span>
            <input v-model="form.password" type="password" autocomplete="current-password" placeholder="至少 6 位" />
          </label>
          <button class="btn btn-primary btn-block auth-submit" :disabled="loading" type="submit">
            <span v-if="loading" class="spinner" />
            <template v-else>{{ mode === 'login' ? '登录' : '注册并登录' }}<Icon name="arrow" :size="17" /></template>
          </button>
        </form>

        <div class="demo-accounts">
          <div class="demo-head"><span>演示账号</span><button type="button" @click="fillDemo">一键填入</button></div>
          <div class="demo-pills">
            <span>{{ demos[role].label }}</span>
            <code>{{ demos[role].username }} / {{ demos[role].password }}</code>
          </div>
        </div>

        <p class="auth-legal">登录即代表你同意课程演示数据的使用范围；本项目不会收集真实支付信息。</p>
      </div>
    </section>
  </div>
</template>
