<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import StatusBadge from '../components/StatusBadge.vue'
import EmptyState from '../components/EmptyState.vue'
import { get, post } from '../api'
import { formatDateTime, statusText, weightText } from '../format'
import { toast } from '../store'

const tokens = ['', 'PENDING_DISPATCH', 'ACCEPTED', 'IN_PROGRESS', 'COMPLETED']
const labels = { '': '全部', PENDING_DISPATCH: '待派单', ACCEPTED: '已接单', IN_PROGRESS: '服务中', COMPLETED: '已完成' }
const active = ref('')
const orders = ref([])
const loading = ref(false)
const detail = ref(null)
const detailLoading = ref(false)
const showCancel = ref(false)
const cancelReason = ref('')

const filtered = computed(() => active.value ? orders.value.filter(o => o.status === active.value) : orders.value)

async function load() {
  loading.value = true
  try { orders.value = await get('/orders') } catch (e) { toast(e.message, 'error') } finally { loading.value = false }
}
async function openDetail(order) {
  detailLoading.value = true
  detail.value = { ...order, items: [], logs: [] }
  try { detail.value = await get(`/orders/${order.id}`) } catch (e) { toast(e.message, 'error') } finally { detailLoading.value = false }
}
function closeDetail() { detail.value = null; showCancel.value = false; cancelReason.value = '' }
async function submitCancel() {
  if (!detail.value) return
  try {
    await post(`/orders/${detail.value.id}/cancel`, { reason: cancelReason.value || '居民取消' })
    toast('订单已取消')
    showCancel.value = false
    closeDetail()
    await load()
  } catch (e) { toast(e.message, 'error') }
}
function canCancel(order) {
  return order && ['PENDING_DISPATCH', 'ACCEPTED'].includes(order.status)
}
function onMessage() { load() }

onMounted(() => {
  load()
  window.addEventListener('gl-message', onMessage)
})
onUnmounted(() => window.removeEventListener('gl-message', onMessage))
</script>

<template>
  <div class="orders-view">
    <div class="page-title">
      <p class="eyebrow">MY ORDERS</p>
      <h2>我的回收订单</h2>
      <p>从预约到完成，每一步都看得见。</p>
    </div>

    <div class="tab-scroll">
      <button v-for="t in tokens" :key="t" type="button" class="tab-pill" :class="{ active: active === t }"
              @click="active = t">{{ labels[t] }}</button>
    </div>

    <div v-if="loading" class="skeleton-list">
      <div v-for="i in 3" :key="i" class="skeleton-card" />
    </div>
    <div v-else-if="filtered.length" class="order-list">
      <article v-for="o in filtered" :key="o.id" class="order-card" @click="openDetail(o)">
        <div class="order-card-head">
          <div><small>订单号</small><strong>{{ o.orderNo }}</strong></div>
          <StatusBadge :status="o.status" />
        </div>
        <div class="order-route">
          <Icon name="pin" :size="16" />
          <span>{{ o.addressDetail }}</span>
        </div>
        <div class="order-meta">
          <span><Icon name="calendar" :size="14" /> {{ o.appointmentDate }} {{ o.timeSlot }}</span>
          <span><Icon name="box" :size="14" /> 预估 {{ weightText(o.estimatedWeight) }}</span>
          <span v-if="o.status === 'COMPLETED'" class="points-gain">+{{ o.pointsAwarded }} 积分</span>
        </div>
        <div class="order-card-foot">
          <span>{{ formatDateTime(o.createdAt) }}</span>
          <span class="text-btn">查看详情 <Icon name="arrow" :size="14" /></span>
        </div>
      </article>
    </div>
    <EmptyState v-else icon="clipboard" title="还没有回收订单"
                text="把家里的纸箱、塑料瓶整理一下，预约第一次上门回收吧。">
      <router-link to="/u/order/new" class="btn btn-primary btn-sm">去预约 <Icon name="arrow" :size="15" /></router-link>
    </EmptyState>

    <Modal v-if="detail" :title="`订单 ${detail.orderNo}`" width="560px" @close="closeDetail">
      <div v-if="detailLoading" class="loading-block"><span class="spinner dark" /> 正在加载订单详情…</div>
      <div v-else class="order-detail">
        <div class="detail-status">
          <StatusBadge :status="detail.status" />
          <span>{{ detail.status === 'PENDING_DISPATCH' ? '正在等待回收员接单' : statusText(detail.status) }}</span>
        </div>

        <div class="info-grid">
          <div><small>预约时间</small><strong>{{ detail.appointmentDate }} {{ detail.timeSlot }}</strong></div>
          <div><small>联系人</small><strong>{{ detail.contactName }} {{ detail.contactPhone }}</strong></div>
          <div class="full"><small>上门地址</small><strong>{{ detail.addressDetail }}</strong></div>
          <div><small>预估重量</small><strong>{{ weightText(detail.estimatedWeight) }}</strong></div>
          <div><small>实际重量</small><strong>{{ weightText(detail.actualWeight) }}</strong></div>
        </div>

        <div class="detail-section">
          <h4>回收明细</h4>
          <div class="mini-table">
            <div v-for="i in detail.items" :key="i.id" class="mini-row">
              <span>{{ i.itemName }}<small>{{ i.categoryName }}</small></span>
              <span>{{ weightText(i.actualWeight || i.estimatedWeight) }}</span>
            </div>
          </div>
        </div>

        <div class="detail-section">
          <h4>订单进度</h4>
          <div class="timeline">
            <div v-for="(log, idx) in detail.logs" :key="log.id" class="timeline-item" :class="{ latest: idx === detail.logs.length - 1 }">
              <span class="timeline-dot" />
              <div><strong>{{ statusText(log.toStatus) }}</strong><p>{{ log.remark || '状态已更新' }}</p><small>{{ formatDateTime(log.createdAt) }}</small></div>
            </div>
            <div v-if="!detail.logs?.length" class="muted">暂无状态记录</div>
          </div>
        </div>

        <div v-if="detail.cancelReason" class="cancel-note">取消原因：{{ detail.cancelReason }}</div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="closeDetail">关闭</button>
        <button v-if="canCancel(detail)" class="btn btn-danger-soft" type="button" @click="showCancel = true">取消订单</button>
      </template>
    </Modal>

    <Modal v-if="showCancel" title="取消订单" width="420px" @close="showCancel = false">
      <p class="modal-text">取消后回收员将收到通知。已接单的订单请填写取消原因。</p>
      <textarea v-model="cancelReason" class="textarea" rows="3" maxlength="120" placeholder="例如：时间安排有变" />
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="showCancel = false">再想想</button>
        <button class="btn btn-danger" type="button" @click="submitCancel">确认取消</button>
      </template>
    </Modal>
  </div>
</template>
