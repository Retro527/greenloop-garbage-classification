<script setup>
import { computed, onMounted, ref } from 'vue'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import StatusBadge from '../components/StatusBadge.vue'
import { get, post } from '../api'
import { formatDateTime, statusText, weightText } from '../format'
import { toast } from '../store'

const orders = ref([])
const active = ref('')
const keyword = ref('')
const detail = ref(null)
const detailLoading = ref(false)
const cancelTarget = ref(null)
const cancelReason = ref('')

const tabs = [
  { key: '', label: '全部' },
  { key: 'PENDING_DISPATCH', label: '待派单' },
  { key: 'ACCEPTED', label: '已接单' },
  { key: 'IN_PROGRESS', label: '服务中' },
  { key: 'COMPLETED', label: '已完成' },
  { key: 'CANCELLED', label: '已取消' }
]
const filtered = computed(() => {
  let list = orders.value
  if (active.value) list = list.filter(o => o.status === active.value)
  const kw = keyword.value.trim().toLowerCase()
  if (kw) list = list.filter(o => o.orderNo.toLowerCase().includes(kw) || (o.userName || '').toLowerCase().includes(kw) || (o.addressDetail || '').toLowerCase().includes(kw))
  return list
})
const counts = computed(() => ({
  pending: orders.value.filter(o => o.status === 'PENDING_DISPATCH').length,
  active: orders.value.filter(o => ['ACCEPTED', 'IN_PROGRESS'].includes(o.status)).length,
  completed: orders.value.filter(o => o.status === 'COMPLETED').length
}))

async function load() {
  try { orders.value = await get('/admin/orders') } catch (e) { toast(e.message, 'error') }
}
async function openDetail(order) {
  detailLoading.value = true
  detail.value = { ...order, items: [], logs: [] }
  try { detail.value = await get(`/orders/${order.id}`) } catch (e) { toast(e.message, 'error') } finally { detailLoading.value = false }
}
async function cancel() {
  try {
    await post(`/admin/orders/${cancelTarget.value.id}/cancel`, { reason: cancelReason.value || '管理员取消' })
    toast('订单已取消')
    cancelTarget.value = null
    cancelReason.value = ''
    detail.value = null
    await load()
  } catch (e) { toast(e.message, 'error') }
}
function canCancel(o) { return o && ['PENDING_DISPATCH', 'ACCEPTED', 'IN_PROGRESS'].includes(o.status) }
onMounted(load)
</script>

<template>
  <div class="admin-page">
    <div class="admin-toolbar">
      <div class="toolbar-left">
        <div class="search-inline"><Icon name="search" :size="17" /><input v-model="keyword" placeholder="搜索订单号、居民或地址" /></div>
        <span class="soft-count">待派单 {{ counts.pending }} · 进行中 {{ counts.active }} · 已完成 {{ counts.completed }}</span>
      </div>
      <button class="btn btn-ghost btn-sm" type="button" @click="load"><Icon name="refresh" :size="15" /> 刷新</button>
    </div>

    <div class="tab-scroll">
      <button v-for="t in tabs" :key="t.key" type="button" class="tab-pill" :class="{ active: active === t.key }" @click="active = t.key">
        {{ t.label }}<span v-if="t.key === 'PENDING_DISPATCH' && counts.pending" class="tab-count">{{ counts.pending }}</span>
      </button>
    </div>

    <section class="panel">
      <div class="table-wrap">
        <table class="data-table">
          <thead><tr><th>订单</th><th>居民</th><th>回收员</th><th>预约时间</th><th>重量</th><th>状态</th><th>创建时间</th><th class="right">操作</th></tr></thead>
          <tbody>
            <tr v-for="o in filtered" :key="o.id">
              <td><strong>{{ o.orderNo }}</strong><div class="sub-text">{{ o.addressDetail }}</div></td>
              <td>{{ o.userName }}<div class="sub-text">{{ o.contactPhone }}</div></td>
              <td>{{ o.recyclerName || '—' }}</td>
              <td>{{ o.appointmentDate }}<div class="sub-text">{{ o.timeSlot }}</div></td>
              <td>{{ weightText(o.actualWeight || o.estimatedWeight) }}</td>
              <td><StatusBadge :status="o.status" /></td>
              <td class="muted">{{ formatDateTime(o.createdAt) }}</td>
              <td class="right">
                <button class="text-btn" type="button" @click="openDetail(o)">详情</button>
                <button v-if="canCancel(o)" class="text-btn danger-text" type="button" @click="cancelTarget = o">取消</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!filtered.length" class="table-empty">没有匹配的订单</div>
      </div>
    </section>

    <Modal v-if="detail" :title="`订单 ${detail.orderNo}`" width="600px" @close="detail = null">
      <div v-if="detailLoading" class="loading-block"><span class="spinner dark" /> 加载中…</div>
      <div v-else class="order-detail">
        <div class="detail-status"><StatusBadge :status="detail.status" /><span>{{ statusText(detail.status) }}</span></div>
        <div class="info-grid">
          <div><small>居民</small><strong>{{ detail.userName }} · {{ detail.contactPhone }}</strong></div>
          <div><small>回收员</small><strong>{{ detail.recyclerName || '待分配' }}</strong></div>
          <div class="full"><small>地址</small><strong>{{ detail.addressDetail }}</strong></div>
          <div><small>预约</small><strong>{{ detail.appointmentDate }} {{ detail.timeSlot }}</strong></div>
          <div><small>重量</small><strong>{{ weightText(detail.actualWeight || detail.estimatedWeight) }}</strong></div>
        </div>
        <div class="detail-section"><h4>回收明细</h4>
          <div class="mini-table">
            <div v-for="i in detail.items" :key="i.id" class="mini-row"><span>{{ i.itemName }}<small>{{ i.categoryName }}</small></span><span>{{ weightText(i.actualWeight || i.estimatedWeight) }}</span></div>
          </div>
        </div>
        <div class="detail-section"><h4>状态时间线</h4>
          <div class="timeline">
            <div v-for="(log, idx) in detail.logs" :key="log.id" class="timeline-item" :class="{ latest: idx === detail.logs.length - 1 }">
              <span class="timeline-dot" /><div><strong>{{ statusText(log.toStatus) }}</strong><p>{{ log.remark }}</p><small>{{ formatDateTime(log.createdAt) }}</small></div>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="detail = null">关闭</button>
        <button v-if="canCancel(detail)" class="btn btn-danger-soft" type="button" @click="cancelTarget = detail; detail = null">取消订单</button>
      </template>
    </Modal>

    <Modal v-if="cancelTarget" title="取消订单" width="420px" @close="cancelTarget = null">
      <p class="modal-text">取消订单 {{ cancelTarget.orderNo }}，双方都会收到通知。</p>
      <textarea v-model="cancelReason" class="textarea" rows="3" maxlength="120" placeholder="填写取消原因" />
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="cancelTarget = null">返回</button>
        <button class="btn btn-danger" type="button" @click="cancel">确认取消</button>
      </template>
    </Modal>
  </div>
</template>
