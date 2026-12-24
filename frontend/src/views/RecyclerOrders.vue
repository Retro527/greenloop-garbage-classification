<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import StatusBadge from '../components/StatusBadge.vue'
import EmptyState from '../components/EmptyState.vue'
import { get, post } from '../api'
import { formatDateTime, weightText } from '../format'
import { toast } from '../store'

const tabs = [
  { key: '', label: '全部' },
  { key: 'ACCEPTED', label: '待上门' },
  { key: 'IN_PROGRESS', label: '服务中' },
  { key: 'COMPLETED', label: '已完成' }
]
const active = ref('')
const orders = ref([])
const loading = ref(false)
const detail = ref(null)
const detailLoading = ref(false)
const weights = reactive({})
const submitting = ref(false)

const filtered = computed(() => active.value ? orders.value.filter(o => o.status === active.value) : orders.value)
const totalWeight = computed(() => Object.values(weights).reduce((sum, w) => sum + (Number(w) || 0), 0))

async function load() {
  loading.value = true
  try { orders.value = await get('/orders') } catch (e) { toast(e.message, 'error') } finally { loading.value = false }
}
async function openDetail(order) {
  detailLoading.value = true
  detail.value = { ...order, items: [], logs: [] }
  try {
    detail.value = await get(`/orders/${order.id}`)
    Object.keys(weights).forEach(k => delete weights[k])
    detail.value.items.forEach(i => { weights[i.id] = Number(i.actualWeight || i.estimatedWeight || 0) })
  } catch (e) { toast(e.message, 'error') } finally { detailLoading.value = false }
}
async function arrive(order) {
  try {
    await post(`/orders/${order.id}/arrive`)
    toast('已开始服务，请完成称重')
    detail.value = null
    await load()
  } catch (e) { toast(e.message, 'error') }
}
async function complete() {
  if (!detail.value) return
  if (Object.values(weights).some(w => !w || Number(w) <= 0)) {
    toast('请填写每个品类的实际重量', 'error'); return
  }
  submitting.value = true
  try {
    await post(`/orders/${detail.value.id}/complete`, {
      items: detail.value.items.map(i => ({ orderItemId: i.id, actualWeight: Number(weights[i.id]) }))
    })
    toast('订单已完成，积分已发放给居民')
    detail.value = null
    await load()
  } catch (e) { toast(e.message, 'error') } finally { submitting.value = false }
}
function onMessage() { load() }
onMounted(() => {
  load()
  window.addEventListener('gl-message', onMessage)
})
onUnmounted(() => window.removeEventListener('gl-message', onMessage))
</script>

<template>
  <div class="recycler-orders">
    <div class="page-title">
      <p class="eyebrow">MY TASKS</p>
      <h2>我的回收任务</h2>
      <p>按预约时间上门，称重后完成订单。</p>
    </div>

    <div class="tab-scroll">
      <button v-for="t in tabs" :key="t.key" type="button" class="tab-pill" :class="{ active: active === t.key }"
              @click="active = t.key">{{ t.label }}</button>
    </div>

    <div v-if="loading" class="skeleton-list"><div v-for="i in 3" :key="i" class="skeleton-card" /></div>
    <div v-else-if="filtered.length" class="order-list">
      <article v-for="o in filtered" :key="o.id" class="order-card" @click="openDetail(o)">
        <div class="order-card-head">
          <div><small>订单号</small><strong>{{ o.orderNo }}</strong></div>
          <StatusBadge :status="o.status" />
        </div>
        <div class="order-route"><Icon name="pin" :size="16" /><span>{{ o.addressDetail }}</span></div>
        <div class="order-meta">
          <span><Icon name="calendar" :size="14" /> {{ o.appointmentDate }} {{ o.timeSlot }}</span>
          <span><Icon name="user" :size="14" /> {{ o.contactName }} {{ o.contactPhone }}</span>
          <span><Icon name="box" :size="14" /> {{ weightText(o.actualWeight || o.estimatedWeight) }}</span>
        </div>
        <div class="order-card-foot">
          <span>{{ formatDateTime(o.createdAt) }}</span>
          <span class="text-btn">{{ o.status === 'COMPLETED' ? '查看详情' : '去处理' }} <Icon name="arrow" :size="14" /></span>
        </div>
      </article>
    </div>
    <EmptyState v-else icon="truck" title="暂时没有任务"
                text="去接单大厅看看，或者休息一下等新订单。" />

    <Modal v-if="detail" :title="`订单 ${detail.orderNo}`" width="560px" @close="detail = null">
      <div v-if="detailLoading" class="loading-block"><span class="spinner dark" /> 正在加载…</div>
      <div v-else class="order-detail">
        <div class="detail-status">
          <StatusBadge :status="detail.status" />
          <span>{{ detail.contactName }} · {{ detail.contactPhone }}</span>
        </div>
        <div class="info-grid">
          <div><small>预约时间</small><strong>{{ detail.appointmentDate }} {{ detail.timeSlot }}</strong></div>
          <div><small>预估重量</small><strong>{{ weightText(detail.estimatedWeight) }}</strong></div>
          <div class="full"><small>上门地址</small><strong>{{ detail.addressDetail }}</strong></div>
          <div v-if="detail.remark" class="full"><small>居民备注</small><strong>{{ detail.remark }}</strong></div>
        </div>

        <div class="detail-section">
          <h4>称重明细</h4>
          <div class="weigh-list">
            <div v-for="i in detail.items" :key="i.id" class="weigh-row">
              <div><strong>{{ i.itemName }}</strong><small>{{ i.categoryName }} · 预估 {{ weightText(i.estimatedWeight) }}</small></div>
              <label v-if="detail.status === 'IN_PROGRESS'" class="weight-input">
                <input v-model.number="weights[i.id]" type="number" min="0.01" max="50" step="0.1" />
                <span>kg</span>
              </label>
              <strong v-else>{{ weightText(i.actualWeight || i.estimatedWeight) }}</strong>
            </div>
          </div>
          <div v-if="detail.status === 'IN_PROGRESS'" class="weigh-total">合计 <strong>{{ totalWeight.toFixed(1) }} kg</strong></div>
        </div>

        <div class="detail-section">
          <h4>订单进度</h4>
          <div class="timeline">
            <div v-for="(log, idx) in detail.logs" :key="log.id" class="timeline-item" :class="{ latest: idx === detail.logs.length - 1 }">
              <span class="timeline-dot" />
              <div><strong>{{ log.toStatus === 'ACCEPTED' ? '已接单' : log.toStatus === 'IN_PROGRESS' ? '服务中' : '已完成' }}</strong>
                <p>{{ log.remark }}</p><small>{{ formatDateTime(log.createdAt) }}</small></div>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="detail = null">关闭</button>
        <button v-if="detail?.status === 'ACCEPTED'" class="btn btn-primary" type="button" @click="arrive(detail)">
          到达现场 <Icon name="truck" :size="16" />
        </button>
        <button v-if="detail?.status === 'IN_PROGRESS'" class="btn btn-primary" :disabled="submitting" type="button" @click="complete">
          <span v-if="submitting" class="spinner" />
          <template v-else>确认完成 · 发放积分</template>
        </button>
      </template>
    </Modal>
  </div>
</template>
