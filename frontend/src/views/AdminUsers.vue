<script setup>
import { computed, onMounted, ref } from 'vue'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import { get, put } from '../api'
import { formatDate } from '../format'
import { toast } from '../store'

const users = ref([])
const role = ref('')
const keyword = ref('')
const target = ref(null)

const filtered = computed(() => {
  let list = users.value
  if (role.value) list = list.filter(u => u.role === role.value)
  const kw = keyword.value.trim().toLowerCase()
  if (kw) list = list.filter(u => u.username.toLowerCase().includes(kw) || (u.nickname || '').toLowerCase().includes(kw) || (u.phone || '').includes(kw))
  return list
})
const counts = computed(() => ({
  USER: users.value.filter(u => u.role === 'USER').length,
  RECYCLER: users.value.filter(u => u.role === 'RECYCLER').length,
  ADMIN: users.value.filter(u => u.role === 'ADMIN').length
}))
const roleText = (r) => ({ USER: '居民', RECYCLER: '回收员', ADMIN: '管理员' }[r] || r)

async function load() {
  try { users.value = await get('/admin/users') } catch (e) { toast(e.message, 'error') }
}
async function toggle() {
  const next = target.value.status === 1 ? 0 : 1
  try {
    await put(`/admin/users/${target.value.id}/status`, { status: next })
    toast(next === 1 ? '账号已启用' : '账号已禁用')
    target.value = null
    await load()
  } catch (e) { toast(e.message, 'error') }
}
onMounted(load)
</script>

<template>
  <div class="admin-page">
    <div class="admin-toolbar">
      <div class="toolbar-left">
        <div class="search-inline"><Icon name="search" :size="17" /><input v-model="keyword" placeholder="搜索用户名、昵称或手机号" /></div>
        <span class="soft-count">居民 {{ counts.USER }} · 回收员 {{ counts.RECYCLER }} · 管理员 {{ counts.ADMIN }}</span>
      </div>
      <button class="btn btn-ghost btn-sm" type="button" @click="load"><Icon name="refresh" :size="15" /> 刷新</button>
    </div>

    <div class="filter-chips">
      <button type="button" :class="{ active: !role }" @click="role = ''">全部角色</button>
      <button type="button" :class="{ active: role === 'USER' }" @click="role = 'USER'">居民</button>
      <button type="button" :class="{ active: role === 'RECYCLER' }" @click="role = 'RECYCLER'">回收员</button>
      <button type="button" :class="{ active: role === 'ADMIN' }" @click="role = 'ADMIN'">管理员</button>
    </div>

    <section class="panel">
      <div class="table-wrap">
        <table class="data-table">
          <thead><tr><th>用户</th><th>手机号</th><th>角色</th><th>状态</th><th>注册时间</th><th class="right">操作</th></tr></thead>
          <tbody>
            <tr v-for="u in filtered" :key="u.id">
              <td><div class="user-cell"><span class="avatar small">{{ (u.nickname || u.username).slice(0, 1) }}</span><div><strong>{{ u.nickname }}</strong><div class="sub-text">@{{ u.username }}</div></div></div></td>
              <td>{{ u.phone || '—' }}</td>
              <td><span class="role-pill" :class="`role-${u.role.toLowerCase()}`">{{ roleText(u.role) }}</span></td>
              <td><span class="badge" :class="u.status === 1 ? 'badge-green' : 'badge-red'"><i class="badge-dot" />{{ u.status === 1 ? '正常' : '禁用' }}</span></td>
              <td class="muted">{{ formatDate(u.createdAt) }}</td>
              <td class="right">
                <button class="text-btn" :class="{ 'danger-text': u.status === 1 }" type="button"
                        :disabled="u.role === 'ADMIN'" @click="target = u">{{ u.status === 1 ? '禁用' : '启用' }}</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!filtered.length" class="table-empty">没有匹配的用户</div>
      </div>
    </section>

    <Modal v-if="target" :title="target.status === 1 ? '禁用账号' : '启用账号'" width="400px" @close="target = null">
      <p class="modal-text">
        确定{{ target.status === 1 ? '禁用' : '启用' }}“{{ target.nickname }}（@{{ target.username }}）”吗？
        {{ target.status === 1 ? '禁用后该账号将无法登录，已登录 Token 也会失效。' : '启用后可以正常登录。' }}
      </p>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="target = null">取消</button>
        <button class="btn" :class="target.status === 1 ? 'btn-danger' : 'btn-primary'" type="button" @click="toggle">确认</button>
      </template>
    </Modal>
  </div>
</template>
