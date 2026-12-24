<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import EmptyState from '../components/EmptyState.vue'
import { del, get, post, put } from '../api'
import { state, logout, toast, updateUser } from '../store'

const router = useRouter()
const isUser = state.user?.role === 'USER'
const points = ref({ balance: 0, totalEarned: 0 })
const stats = ref({ completedOrders: 0, totalWeight: 0, inProgressOrders: 0 })
const addresses = ref([])
const profile = reactive({ nickname: state.user?.nickname || '', phone: state.user?.phone || '' })
const saving = ref(false)
const showAddress = ref(false)
const editingId = ref(null)
const addressForm = reactive({ contactName: '', phone: '', detail: '', isDefault: false })
const deleteTarget = ref(null)

async function load() {
  try {
    if (isUser) {
      const [p, a] = await Promise.all([get('/points/account'), get('/addresses')])
      points.value = p
      addresses.value = a
    } else {
      stats.value = await get('/recycler/stats')
    }
  } catch (e) { toast(e.message, 'error') }
}
async function saveProfile() {
  if (!profile.nickname.trim()) { toast('昵称不能为空', 'error'); return }
  saving.value = true
  try {
    const user = await put('/users/me', { nickname: profile.nickname, phone: profile.phone })
    updateUser(user)
    toast('资料已更新')
  } catch (e) { toast(e.message, 'error') } finally { saving.value = false }
}
function openAddress(address = null) {
  editingId.value = address?.id || null
  addressForm.contactName = address?.contactName || state.user?.nickname || ''
  addressForm.phone = address?.phone || state.user?.phone || ''
  addressForm.detail = address?.detail || ''
  addressForm.isDefault = address?.isDefault || false
  showAddress.value = true
}
async function saveAddress() {
  if (!addressForm.contactName || !addressForm.phone || !addressForm.detail) {
    toast('请填写完整的地址信息', 'error'); return
  }
  try {
    if (editingId.value) await put(`/addresses/${editingId.value}`, { ...addressForm })
    else await post('/addresses', { ...addressForm })
    showAddress.value = false
    toast(editingId.value ? '地址已更新' : '地址已添加')
    await load()
  } catch (e) { toast(e.message, 'error') }
}
async function removeAddress() {
  try {
    await del(`/addresses/${deleteTarget.value.id}`)
    deleteTarget.value = null
    toast('地址已删除')
    await load()
  } catch (e) { toast(e.message, 'error') }
}
function doLogout() {
  logout()
  router.push(isUser ? '/u/login' : '/r/login')
}
onMounted(load)
</script>

<template>
  <div class="profile-view">
    <section class="profile-hero">
      <span class="avatar avatar-xl">{{ (state.user?.nickname || '绿').slice(0, 1) }}</span>
      <div class="profile-hero-main">
        <span class="profile-role">{{ isUser ? '居民用户' : '回收员' }}</span>
        <h2>{{ state.user?.nickname }}</h2>
        <p>@{{ state.user?.username }} · {{ state.user?.phone || '未填写手机号' }}</p>
      </div>
      <button class="icon-btn light" type="button" title="退出登录" @click="doLogout"><Icon name="logout" :size="19" /></button>
    </section>

    <div v-if="isUser" class="profile-stats">
      <div><strong>{{ points.balance }}</strong><small>可用积分</small></div>
      <div><strong>{{ points.totalEarned }}</strong><small>累计获得</small></div>
      <div><strong>{{ addresses.length }}</strong><small>收货地址</small></div>
    </div>
    <div v-else class="profile-stats">
      <div><strong>{{ stats.completedOrders }}</strong><small>完成订单</small></div>
      <div><strong>{{ stats.totalWeight }}</strong><small>回收重量 kg</small></div>
      <div><strong>{{ stats.inProgressOrders }}</strong><small>进行中</small></div>
    </div>

    <section class="form-card">
      <div class="form-section-head">
        <span class="step-num"><Icon name="user" :size="16" /></span>
        <div><h3>个人资料</h3><p>修改昵称和联系电话</p></div>
      </div>
      <div class="form-grid">
        <label class="field"><span>昵称</span><input v-model.trim="profile.nickname" maxlength="20" /></label>
        <label class="field"><span>手机号</span><input v-model.trim="profile.phone" maxlength="20" /></label>
      </div>
      <button class="btn btn-primary btn-sm align-right" :disabled="saving" type="button" @click="saveProfile">
        {{ saving ? '保存中…' : '保存资料' }}
      </button>
    </section>

    <template v-if="isUser">
      <section class="form-card">
        <div class="form-section-head">
          <span class="step-num"><Icon name="pin" :size="16" /></span>
          <div><h3>收货地址</h3><p>预约回收时选择上门地址</p></div>
          <button class="text-btn" type="button" @click="openAddress()"><Icon name="plus" :size="15" /> 新增</button>
        </div>
        <div v-if="addresses.length" class="address-manage">
          <div v-for="a in addresses" :key="a.id" class="address-card">
            <div class="address-card-top">
              <strong>{{ a.contactName }} <small>{{ a.phone }}</small></strong>
              <span v-if="a.isDefault" class="tag-soft">默认</span>
            </div>
            <p>{{ a.detail }}</p>
            <div class="address-actions">
              <button type="button" @click="openAddress(a)"><Icon name="edit" :size="14" /> 编辑</button>
              <button type="button" class="danger-text" @click="deleteTarget = a"><Icon name="trash" :size="14" /> 删除</button>
            </div>
          </div>
        </div>
        <EmptyState v-else icon="pin" title="还没有地址" text="添加一个常用地址，下次预约会更快。">
          <button class="btn btn-soft btn-sm" type="button" @click="openAddress()">添加地址</button>
        </EmptyState>
      </section>

      <section class="form-card">
        <div class="form-section-head">
          <span class="step-num"><Icon name="leaf" :size="16" /></span>
          <div><h3>积分说明</h3><p>可回收物 8 分/kg，厨余垃圾 5 分/kg</p></div>
        </div>
        <p class="muted small-text">订单完成后自动结算；积分可在积分商城兑换商品。若对重量有疑问，请在完成后 24 小时内联系管理员。</p>
      </section>
    </template>

    <button class="btn btn-danger-soft btn-block logout-btn" type="button" @click="doLogout">
      <Icon name="logout" :size="16" /> 退出登录
    </button>

    <Modal v-if="showAddress" :title="editingId ? '编辑地址' : '新增地址'" width="440px" @close="showAddress = false">
      <div class="form-grid">
        <label class="field"><span>联系人</span><input v-model.trim="addressForm.contactName" maxlength="20" /></label>
        <label class="field"><span>手机号</span><input v-model.trim="addressForm.phone" maxlength="20" /></label>
        <label class="field full"><span>详细地址</span><input v-model.trim="addressForm.detail" maxlength="120" /></label>
        <label class="check-line"><input v-model="addressForm.isDefault" type="checkbox" /> 设为默认地址</label>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="showAddress = false">取消</button>
        <button class="btn btn-primary" type="button" @click="saveAddress">保存</button>
      </template>
    </Modal>

    <Modal v-if="deleteTarget" title="删除地址" width="400px" @close="deleteTarget = null">
      <p class="modal-text">确定删除“{{ deleteTarget.detail }}”吗？删除后不影响历史订单。</p>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button>
        <button class="btn btn-danger" type="button" @click="removeAddress">确认删除</button>
      </template>
    </Modal>
  </div>
</template>
