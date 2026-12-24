<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import EmptyState from '../components/EmptyState.vue'
import { get, post } from '../api'
import { formatDateTime } from '../format'
import { toast } from '../store'

const points = ref({ balance: 0, totalEarned: 0, totalSpent: 0 })
const products = ref([])
const orders = ref([])
const addresses = ref([])
const selected = ref(null)
const submitting = ref(false)
const form = reactive({ quantity: 1, receiverName: '', receiverPhone: '', addressDetail: '' })

const productIcon = (index) => ['bag', 'gift', 'leaf', 'box', 'spark', 'recycle'][index % 6]
const totalCost = computed(() => selected.value ? selected.value.pointsPrice * form.quantity : 0)
const canRedeem = computed(() => selected.value && points.value.balance >= totalCost.value && selected.value.stock >= form.quantity)

async function load() {
  try {
    const [p, pr, o, a] = await Promise.all([
      get('/points/account'), get('/mall/products'), get('/mall/orders'), get('/addresses')
    ])
    points.value = p
    products.value = pr
    orders.value = o
    addresses.value = a
    const def = a.find(x => x.isDefault) || a[0]
    if (def) {
      form.receiverName = def.contactName
      form.receiverPhone = def.phone
      form.addressDetail = def.detail
    }
  } catch (e) { toast(e.message, 'error') }
}

function openRedeem(product) {
  if (product.stock <= 0) { toast('该商品暂时缺货', 'error'); return }
  selected.value = product
  form.quantity = 1
  const def = addresses.value.find(x => x.isDefault) || addresses.value[0]
  if (def) {
    form.receiverName = def.contactName
    form.receiverPhone = def.phone
    form.addressDetail = def.detail
  }
}

async function redeem() {
  if (!form.receiverName || !form.receiverPhone || !form.addressDetail) {
    toast('请填写完整的收货信息', 'error'); return
  }
  if (!canRedeem.value) {
    toast(points.value.balance < totalCost.value ? '积分不足' : '库存不足', 'error'); return
  }
  submitting.value = true
  try {
    await post('/mall/orders', { productId: selected.value.id, ...form })
    toast('兑换成功，等待发货')
    selected.value = null
    await load()
  } catch (e) { toast(e.message, 'error') } finally { submitting.value = false }
}

onMounted(load)
</script>

<template>
  <div class="mall-view">
    <section class="points-hero">
      <div class="points-hero-top">
        <span class="points-badge"><Icon name="leaf" :size="15" /> 环保积分</span>
        <span class="points-hero-meta">累计获得 {{ points.totalEarned }}</span>
      </div>
      <strong class="points-big">{{ points.balance }}</strong>
      <p>每一次正确分类，都在为地球攒一点绿。</p>
      <div class="points-rule">
        <span>可回收物 8 积分/kg</span><i /><span>厨余垃圾 5 积分/kg</span>
      </div>
      <div class="points-orbit" />
    </section>

    <div class="section-head">
      <div><p class="eyebrow">REDEEM</p><h3>积分好物</h3></div>
      <span class="soft-count">{{ products.length }} 件</span>
    </div>

    <div class="product-grid">
      <button v-for="(p, idx) in products" :key="p.id" class="product-card" type="button"
              :disabled="p.stock <= 0" @click="openRedeem(p)">
        <div class="product-art" :class="`art-${idx % 4}`">
          <Icon :name="productIcon(idx)" :size="30" />
          <span v-if="p.stock <= 0" class="sold-out">缺货</span>
        </div>
        <div class="product-info">
          <strong>{{ p.name }}</strong>
          <small>{{ p.description }}</small>
          <div class="product-foot">
            <span class="price"><Icon name="leaf" :size="14" /> {{ p.pointsPrice }}</span>
            <span class="stock">余 {{ p.stock }}</span>
          </div>
        </div>
      </button>
    </div>

    <div class="section-head">
      <div><p class="eyebrow">HISTORY</p><h3>我的兑换</h3></div>
    </div>
    <div v-if="orders.length" class="redeem-list">
      <div v-for="o in orders" :key="o.id" class="redeem-row">
        <span class="redeem-icon"><Icon name="gift" :size="18" /></span>
        <div><strong>{{ o.productName }} × {{ o.quantity }}</strong><small>{{ formatDateTime(o.createdAt) }}</small></div>
        <span class="redeem-cost">-{{ o.pointsCost }}</span>
      </div>
    </div>
    <EmptyState v-else icon="gift" title="还没有兑换记录"
                text="完成一次回收，用积分换一件喜欢的小物吧。" />

    <Modal v-if="selected" :title="`兑换 ${selected.name}`" width="460px" @close="selected = null">
      <div class="redeem-modal">
        <div class="redeem-product">
          <div class="product-art small"><Icon :name="productIcon(products.indexOf(selected))" :size="24" /></div>
          <div><strong>{{ selected.name }}</strong><p>{{ selected.description }}</p></div>
        </div>
        <div class="redeem-line">
          <span>兑换数量</span>
          <div class="qty-control">
            <button type="button" @click="form.quantity = Math.max(1, form.quantity - 1)">−</button>
            <span>{{ form.quantity }}</span>
            <button type="button" @click="form.quantity = Math.min(selected.stock, 10, form.quantity + 1)">+</button>
          </div>
        </div>
        <div class="redeem-line"><span>消耗积分</span><strong class="price">{{ totalCost }}</strong></div>
        <div class="form-grid">
          <label class="field"><span>收货人</span><input v-model.trim="form.receiverName" maxlength="20" /></label>
          <label class="field"><span>手机号</span><input v-model.trim="form.receiverPhone" maxlength="20" /></label>
          <label class="field full"><span>收货地址</span><input v-model.trim="form.addressDetail" maxlength="120" /></label>
        </div>
        <p class="modal-hint">兑换后积分立即扣除，商品由管理员安排发货。</p>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="selected = null">取消</button>
        <button class="btn btn-primary" type="button" :disabled="!canRedeem || submitting" @click="redeem">
          <span v-if="submitting" class="spinner" />
          <template v-else>确认兑换 · {{ totalCost }} 积分</template>
        </button>
      </template>
    </Modal>
  </div>
</template>
