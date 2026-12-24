<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import { get, post } from '../api'
import { addDaysISO, todayISO, weekday } from '../format'
import { toast } from '../store'

const route = useRoute()
const router = useRouter()
const addresses = ref([])
const categories = ref([])
const items = ref([])
const addressId = ref(null)
const appointmentDate = ref(addDaysISO(1))
const timeSlot = ref('14:00-18:00')
const remark = ref('')
const activeCategory = ref(null)
const selected = reactive({})
const submitting = ref(false)
const showAddress = ref(false)
const newAddress = reactive({ contactName: '', phone: '', detail: '', isDefault: false })

const dates = computed(() => Array.from({ length: 7 }, (_, i) => {
  const value = addDaysISO(i + 1)
  return { value, day: value.slice(5), week: weekday(value) }
}))
const slots = ['09:00-12:00', '14:00-18:00', '19:00-21:00']
const filteredItems = computed(() => activeCategory.value
  ? items.value.filter(i => i.categoryId === activeCategory.value)
  : items.value)
const selectedList = computed(() => Object.entries(selected).map(([id, weight]) => ({
  item: items.value.find(i => i.id === Number(id)),
  weight: Number(weight) || 0
})).filter(x => x.item))
const totalWeight = computed(() => selectedList.value.reduce((sum, x) => sum + x.weight, 0))

function toggle(item) {
  if (selected[item.id] !== undefined) delete selected[item.id]
  else selected[item.id] = 1
}
function isSelected(id) { return selected[id] !== undefined }

async function load() {
  try {
    const [a, c, i] = await Promise.all([get('/addresses'), get('/categories'), get('/items')])
    addresses.value = a
    categories.value = c
    items.value = i
    if (!addressId.value) addressId.value = a.find(x => x.isDefault)?.id || a[0]?.id || null
    const wanted = Number(route.query.itemId)
    if (wanted && i.some(x => x.id === wanted)) selected[wanted] = 1
  } catch (e) {
    toast(e.message, 'error')
  }
}

async function addAddress() {
  if (!newAddress.contactName || !newAddress.phone || !newAddress.detail) {
    toast('请填写完整地址信息', 'error')
    return
  }
  try {
    const created = await post('/addresses', { ...newAddress })
    showAddress.value = false
    newAddress.contactName = ''
    newAddress.phone = ''
    newAddress.detail = ''
    await load()
    addressId.value = created.id
    toast('地址已添加')
  } catch (e) {
    toast(e.message, 'error')
  }
}

async function submit() {
  if (!addressId.value) { toast('请先选择上门地址', 'error'); return }
  if (!selectedList.value.length) { toast('请至少选择一个回收品类', 'error'); return }
  if (totalWeight.value < 0.5 || totalWeight.value > 50) {
    toast('预估总重量需在 0.5–50kg 之间', 'error')
    return
  }
  submitting.value = true
  try {
    await post('/orders', {
      addressId: addressId.value,
      appointmentDate: appointmentDate.value,
      timeSlot: timeSlot.value,
      remark: remark.value,
      items: selectedList.value.map(x => ({ itemId: x.item.id, estimatedWeight: x.weight }))
    })
    toast('预约成功，等待回收员接单')
    router.push('/u/orders')
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="order-create">
    <div class="page-title">
      <p class="eyebrow">NEW PICKUP</p>
      <h2>预约上门回收</h2>
      <p>选择地址、时间和物品，回收员接单后会上门称重。</p>
    </div>

    <section class="form-card">
      <div class="form-section-head">
        <span class="step-num">1</span>
        <div><h3>上门地址</h3><p>回收员将按此地址上门</p></div>
        <button class="text-btn" type="button" @click="showAddress = true"><Icon name="plus" :size="15" /> 新增</button>
      </div>
      <div v-if="addresses.length" class="address-list">
        <label v-for="a in addresses" :key="a.id" class="address-option" :class="{ active: addressId === a.id }">
          <input v-model="addressId" type="radio" :value="a.id" />
          <span class="address-radio" />
          <span class="address-content">
            <strong>{{ a.contactName }} <small>{{ a.phone }}</small></strong>
            <span>{{ a.detail }}</span>
          </span>
          <span v-if="a.isDefault" class="tag-soft">默认</span>
        </label>
      </div>
      <div v-else class="inline-empty">
        <p>还没有收货地址，先添加一个吧。</p>
        <button class="btn btn-soft btn-sm" type="button" @click="showAddress = true">添加地址</button>
      </div>
    </section>

    <section class="form-card">
      <div class="form-section-head">
        <span class="step-num">2</span>
        <div><h3>预约时间</h3><p>至少提前 2 小时，可预约未来 7 天</p></div>
      </div>
      <div class="date-scroll">
        <button v-for="d in dates" :key="d.value" class="date-chip" :class="{ active: appointmentDate === d.value }"
                type="button" @click="appointmentDate = d.value">
          <small>{{ d.week }}</small><strong>{{ d.day }}</strong>
        </button>
      </div>
      <div class="slot-list">
        <button v-for="s in slots" :key="s" class="slot-chip" :class="{ active: timeSlot === s }"
                type="button" @click="timeSlot = s">
          <Icon name="clock" :size="15" /> {{ s }}
        </button>
      </div>
    </section>

    <section class="form-card">
      <div class="form-section-head">
        <span class="step-num">3</span>
        <div><h3>回收物品</h3><p>选择品类并填写预估重量，实际以称重为准</p></div>
        <span class="soft-count">{{ selectedList.length }} 项</span>
      </div>
      <div class="filter-chips">
        <button type="button" :class="{ active: !activeCategory }" @click="activeCategory = null">全部</button>
        <button v-for="c in categories" :key="c.id" type="button"
                :class="{ active: activeCategory === c.id }" @click="activeCategory = c.id">{{ c.name }}</button>
      </div>
      <div class="pick-list">
        <button v-for="item in filteredItems" :key="item.id" class="pick-row"
                :class="{ selected: isSelected(item.id) }" type="button" @click="toggle(item)">
          <span class="check-box"><Icon v-if="isSelected(item.id)" name="check" :size="13" /></span>
          <span class="pick-main">
            <strong>{{ item.name }}</strong>
            <small>{{ item.categoryName }} · {{ item.alias || '可回收' }}</small>
          </span>
          <label v-if="isSelected(item.id)" class="weight-input" @click.stop>
            <input v-model.number="selected[item.id]" type="number" min="0.1" max="50" step="0.5" />
            <span>kg</span>
          </label>
        </button>
      </div>
    </section>

    <section class="form-card">
      <div class="form-section-head">
        <span class="step-num">4</span>
        <div><h3>备注</h3><p>选填，例如“纸箱较多，请带大袋子”</p></div>
      </div>
      <textarea v-model="remark" class="textarea" rows="3" maxlength="255" placeholder="给回收员留言（选填）" />
    </section>

    <div class="order-summary">
      <div>
        <small>预估总重量</small>
        <strong>{{ totalWeight.toFixed(1) }} <em>kg</em></strong>
      </div>
      <button class="btn btn-primary" :disabled="submitting" type="button" @click="submit">
        <span v-if="submitting" class="spinner" />
        <template v-else>提交预约 <Icon name="arrow" :size="16" /></template>
      </button>
    </div>

    <Modal v-if="showAddress" title="新增上门地址" width="440px" @close="showAddress = false">
      <div class="form-grid">
        <label class="field"><span>联系人</span><input v-model.trim="newAddress.contactName" maxlength="20" placeholder="收货人姓名" /></label>
        <label class="field"><span>手机号</span><input v-model.trim="newAddress.phone" maxlength="20" placeholder="联系电话" /></label>
        <label class="field full"><span>详细地址</span><input v-model.trim="newAddress.detail" maxlength="120" placeholder="小区/楼栋/门牌号" /></label>
        <label class="check-line"><input v-model="newAddress.isDefault" type="checkbox" /> 设为默认地址</label>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="showAddress = false">取消</button>
        <button class="btn btn-primary" type="button" @click="addAddress">保存地址</button>
      </template>
    </Modal>
  </div>
</template>
