<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import StatusBadge from '../components/StatusBadge.vue'
import EmptyState from '../components/EmptyState.vue'
import { get, post } from '../api'
import { formatDateTime, weightText } from '../format'
import { state, toast } from '../store'

const router = useRouter()
const pending = ref([])
const stats = ref({ completedOrders: 0, totalWeight: 0, inProgressOrders: 0 })
const loading = ref(false)
const accepting = ref(null)

async function load() {
  loading.value = true
  try {
    const [p, s] = await Promise.all([get('/recycler/pending'), get('/recycler/stats')])
    pending.value = p
    stats.value = s
  } catch (e) { toast(e.message, 'error') } finally { loading.value = false }
}
async function accept(order) {
  accepting.value = order.id
  try {
    await post(`/orders/${order.id}/accept`)
    toast('接单成功，请按预约时间上门')
    await load()
    router.push('/r/orders')
  } catch (e) { toast(e.message, 'error'); await load() } finally { accepting.value = null }
}
function onMessage() { load() }
onMounted(() => {
  load()
  window.addEventListener('gl-message', onMessage)
})
onUnmounted(() => window.removeEventListener('gl-message', onMessage))
</script>

<template>
  <div class="hall-view">
    <section class="recycler-hero">
      <div class="recycler-hero-top">
        <div>
          <p class="eyebrow light">RECYCLER DESK</p>
          <h2>{{ state.user?.nickname }}，今天也辛苦了。</h2>
          <p>接单、上门、称重，让可回收物回到循环里。</p>
        </div>
        <span class="recycler-mark"><Icon name="recycle" :size="28" /></span>
      </div>
      <div class="recycler-stats">
        <div><strong>{{ stats.completedOrders }}</strong><small>累计完成</small></div>
        <div><strong>{{ stats.totalWeight }}</strong><small>回收 kg</small></div>
        <div><strong>{{ pending.length }}</strong><small>待接订单</small></div>
      </div>
    </section>

    <div class="section-head">
      <div><p class="eyebrow">PICKUP REQUESTS</p><h3>接单大厅</h3></div>
      <button class="text-btn" type="button" @click="load"><Icon name="refresh" :size="14" /> 刷新</button>
    </div>

    <div v-if="loading" class="skeleton-list"><div v-for="i in 3" :key="i" class="skeleton-card" /></div>
    <div v-else-if="pending.length" class="pending-list">
      <article v-for="o in pending" :key="o.id" class="pending-card">
        <div class="pending-head">
          <div>
            <span class="badge badge-amber"><i class="badge-dot" /> 待接单</span>
            <strong>{{ o.orderNo }}</strong>
          </div>
          <span class="pending-weight">{{ weightText(o.estimatedWeight) }}</span>
        </div>
        <div class="pending-address"><Icon name="pin" :size="16" /><span>{{ o.addressDetail }}</span></div>
        <div class="pending-meta">
          <span><Icon name="calendar" :size="14" /> {{ o.appointmentDate }} {{ o.timeSlot }}</span>
          <span><Icon name="user" :size="14" /> {{ o.contactName }}</span>
        </div>
        <p v-if="o.remark" class="pending-remark">“{{ o.remark }}”</p>
        <div class="pending-foot">
          <small>{{ formatDateTime(o.createdAt) }} 发布</small>
          <button class="btn btn-primary btn-sm" :disabled="accepting === o.id" type="button" @click="accept(o)">
            <span v-if="accepting === o.id" class="spinner" />
            <template v-else>立即接单 <Icon name="arrow" :size="15" /></template>
          </button>
        </div>
      </article>
    </div>
    <EmptyState v-else icon="recycle" title="暂时没有待接订单"
                text="居民下单后会实时通知你，也可以稍后刷新看看。" />
  </div>
</template>
