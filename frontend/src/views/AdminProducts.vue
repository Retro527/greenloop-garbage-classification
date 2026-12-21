<script setup>
import { onMounted, reactive, ref } from 'vue'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import { get, post, put } from '../api'
import { toast } from '../store'

const products = ref([])
const showForm = ref(false)
const editingId = ref(null)
const form = reactive({ name: '', description: '', pointsPrice: 60, stock: 10, status: 1, imageUrl: '', sort: 99 })
const artIndex = (id) => ['bag', 'gift', 'leaf', 'box', 'spark', 'recycle'][id % 6]

async function load() {
  try { products.value = await get('/admin/products') } catch (e) { toast(e.message, 'error') }
}
function openForm(p = null) {
  editingId.value = p?.id || null
  form.name = p?.name || ''
  form.description = p?.description || ''
  form.pointsPrice = p?.pointsPrice ?? 60
  form.stock = p?.stock ?? 10
  form.status = p?.status ?? 1
  form.imageUrl = p?.imageUrl || ''
  form.sort = p?.sort ?? 99
  showForm.value = true
}
async function save() {
  if (!form.name.trim()) { toast('请输入商品名称', 'error'); return }
  try {
    if (editingId.value) await put(`/admin/products/${editingId.value}`, { ...form })
    else await post('/admin/products', { ...form })
    toast(editingId.value ? '商品已更新' : '商品已新增')
    showForm.value = false
    await load()
  } catch (e) { toast(e.message, 'error') }
}
onMounted(load)
</script>

<template>
  <div class="admin-page">
    <div class="admin-toolbar">
      <p class="muted">商品使用积分兑换，库存为 0 时居民端自动置灰。</p>
      <button class="btn btn-primary btn-sm" type="button" @click="openForm()"><Icon name="plus" :size="16" /> 新增商品</button>
    </div>

    <div class="admin-product-grid">
      <article v-for="p in products" :key="p.id" class="admin-product-card">
        <div class="product-art" :class="`art-${p.id % 4}`">
          <Icon :name="artIndex(p.id)" :size="30" />
          <span v-if="p.status !== 1" class="sold-out">已下架</span>
        </div>
        <div class="product-info">
          <div class="product-title-row"><strong>{{ p.name }}</strong><span class="price">{{ p.pointsPrice }} 分</span></div>
          <small>{{ p.description }}</small>
          <div class="product-foot"><span class="stock">库存 {{ p.stock }}</span><button class="text-btn" type="button" @click="openForm(p)">编辑</button></div>
        </div>
      </article>
    </div>

    <Modal v-if="showForm" :title="editingId ? '编辑商品' : '新增商品'" width="520px" @close="showForm = false">
      <div class="form-grid">
        <label class="field full"><span>商品名称</span><input v-model.trim="form.name" maxlength="64" /></label>
        <label class="field full"><span>商品描述</span><input v-model.trim="form.description" maxlength="200" /></label>
        <label class="field"><span>所需积分</span><input v-model.number="form.pointsPrice" type="number" min="1" /></label>
        <label class="field"><span>库存</span><input v-model.number="form.stock" type="number" min="0" /></label>
        <label class="field"><span>排序</span><input v-model.number="form.sort" type="number" min="0" /></label>
        <label class="check-line"><input v-model="form.status" type="checkbox" :true-value="1" :false-value="0" /> 上架展示</label>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="showForm = false">取消</button>
        <button class="btn btn-primary" type="button" @click="save">保存</button>
      </template>
    </Modal>
  </div>
</template>
