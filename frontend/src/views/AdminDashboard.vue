<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import StatusBadge from '../components/StatusBadge.vue'
import { get } from '../api'
import { formatDateTime, weightText } from '../format'
import { toast } from '../store'

const router = useRouter()
const overview = ref({ users: 0, recyclers: 0, orders: 0, todayOrders: 0, pendingOrders: 0, completedOrders: 0, totalWeight: 0, totalPoints: 0, onlineUsers: 0 })
const trend = ref([])
const recent = ref([])
const loading = ref(false)

const maxOrders = computed(() => Math.max(1, ...trend.value.map(t => t.orders)))
const maxWeight = computed(() => Math.max(1, ...trend.value.map(t => t.weight)))
const completionRate = computed(() => overview.value.orders ? Math.round(overview.value.completedOrders / overview.value.orders * 100) : 0)

async function load() {
  loading.value = true
  try {
    const [o, t, r] = await Promise.all([
      get('/admin/stats/overview'),
      get('/admin/stats/trend?days=7'),
      get('/admin/orders')
    ])
    overview.value = o
    trend.value = t
    recent.value = r.slice(0, 6)
  } catch (e) { toast(e.message, 'error') } finally { loading.value = false }
}
onMounted(load)
</script>

<template>
  <div class="admin-page">
    <div class="admin-toolbar">
      <p class="muted">数据实时汇总自订单、用户、积分与消息模块。</p>
      <button class="btn btn-ghost btn-sm" type="button" @click="load"><Icon name="refresh" :size="15" /> 刷新数据</button>
    </div>

    <div class="stat-grid">
      <article class="stat-card green">
        <span class="stat-icon"><Icon name="users" :size="22" /></span>
        <div><small>居民用户</small><strong>{{ overview.users }}</strong><p>回收员 {{ overview.recyclers }} 人</p></div>
      </article>
      <article class="stat-card blue">
        <span class="stat-icon"><Icon name="clipboard" :size="22" /></span>
        <div><small>今日订单</small><strong>{{ overview.todayOrders }}</strong><p>累计 {{ overview.orders }} 单</p></div>
      </article>
      <article class="stat-card amber">
        <span class="stat-icon"><Icon name="clock" :size="22" /></span>
        <div><small>待派单</small><strong>{{ overview.pendingOrders }}</strong><p>需要回收员接单</p></div>
      </article>
      <article class="stat-card purple">
        <span class="stat-icon"><Icon name="box" :size="22" /></span>
        <div><small>累计回收</small><strong>{{ overview.totalWeight }}<em>kg</em></strong><p>完成率 {{ completionRate }}%</p></div>
      </article>
    </div>

    <div class="admin-grid">
      <section class="panel chart-panel">
        <div class="panel-head">
          <div><p class="eyebrow">LAST 7 DAYS</p><h3>订单与回收趋势</h3></div>
          <div class="legend"><span class="legend-orders">订单</span><span class="legend-weight">重量</span></div>
        </div>
        <div v-if="trend.length" class="bar-chart">
          <div v-for="t in trend" :key="t.date" class="bar-group">
            <div class="bars">
              <div class="bar bar-orders" :style="{ height: `${Math.max(6, t.orders / maxOrders * 100)}%` }" :title="`${t.orders} 单`" />
              <div class="bar bar-weight" :style="{ height: `${Math.max(6, t.weight / maxWeight * 100)}%` }" :title="`${t.weight} kg`" />
            </div>
            <small>{{ t.date }}</small>
          </div>
        </div>
        <div v-else class="chart-empty">暂无趋势数据</div>
      </section>

      <section class="panel quick-panel">
        <div class="panel-head"><div><p class="eyebrow">OVERVIEW</p><h3>运营概况</h3></div></div>
        <div class="quick-stat-list">
          <div><span>已完成订单</span><strong>{{ overview.completedOrders }}</strong></div>
          <div><span>累计发放积分</span><strong>{{ overview.totalPoints }}</strong></div>
          <div><span>当前在线用户</span><strong>{{ overview.onlineUsers }}</strong></div>
        </div>
        <div class="quick-actions">
          <button type="button" @click="router.push('/admin/items')"><Icon name="leaf" :size="17" /> 维护知识库</button>
          <button type="button" @click="router.push('/admin/orders')"><Icon name="clipboard" :size="17" /> 处理订单</button>
          <button type="button" @click="router.push('/admin/products')"><Icon name="gift" :size="17" /> 管理商品</button>
        </div>
      </section>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div><p class="eyebrow">RECENT</p><h3>最近订单</h3></div>
        <button class="text-btn" type="button" @click="router.push('/admin/orders')">查看全部 <Icon name="arrow" :size="14" /></button>
      </div>
      <div class="table-wrap">
        <table class="data-table">
          <thead><tr><th>订单号</th><th>居民</th><th>预约时间</th><th>重量</th><th>状态</th><th>创建时间</th></tr></thead>
          <tbody>
            <tr v-for="o in recent" :key="o.id">
              <td><strong>{{ o.orderNo }}</strong></td>
              <td>{{ o.userName }}</td>
              <td>{{ o.appointmentDate }} {{ o.timeSlot }}</td>
              <td>{{ weightText(o.actualWeight || o.estimatedWeight) }}</td>
              <td><StatusBadge :status="o.status" /></td>
              <td class="muted">{{ formatDateTime(o.createdAt) }}</td>
            </tr>
          </tbody>
        </table>
        <div v-if="!recent.length" class="table-empty">暂无订单</div>
      </div>
    </section>
  </div>
</template>
