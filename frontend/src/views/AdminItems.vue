<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import { del, get, post, put } from '../api'
import { toast } from '../store'

const categories = ref([])
const items = ref([])
const keyword = ref('')
const activeCategory = ref(null)
const showForm = ref(false)
const editingId = ref(null)
const deleteTarget = ref(null)
const showCategories = ref(false)
const categoryForm = reactive({ id: null, code: '', name: '', color: '#2F7D59', pointsPerKg: 0, description: '', sort: 99 })
const deletingCategory = ref(null)
const form = reactive({ categoryId: null, name: '', alias: '', tips: '', status: 1 })

const filtered = computed(() => {
  let list = items.value
  if (activeCategory.value) list = list.filter(i => i.categoryId === activeCategory.value)
  const kw = keyword.value.trim().toLowerCase()
  if (kw) list = list.filter(i => i.name.toLowerCase().includes(kw) || (i.alias || '').toLowerCase().includes(kw))
  return list
})
const activeCount = computed(() => items.value.filter(i => i.status === 1).length)

async function load() {
  try {
    const [c, i] = await Promise.all([get('/admin/categories'), get('/admin/items')])
    categories.value = c
    items.value = i
  } catch (e) { toast(e.message, 'error') }
}
function openForm(item = null) {
  editingId.value = item?.id || null
  form.categoryId = item?.categoryId || categories.value[0]?.id || null
  form.name = item?.name || ''
  form.alias = item?.alias || ''
  form.tips = item?.tips || ''
  form.status = item?.status ?? 1
  showForm.value = true
}
async function save() {
  if (!form.name.trim()) { toast('请输入条目名称', 'error'); return }
  if (!form.categoryId) { toast('请选择分类', 'error'); return }
  try {
    if (editingId.value) await put(`/admin/items/${editingId.value}`, { ...form })
    else await post('/admin/items', { ...form })
    toast(editingId.value ? '条目已更新' : '条目已新增')
    showForm.value = false
    await load()
  } catch (e) { toast(e.message, 'error') }
}
async function remove() {
  try {
    await del(`/admin/items/${deleteTarget.value.id}`)
    toast('条目已下架（逻辑删除）')
    deleteTarget.value = null
    await load()
  } catch (e) { toast(e.message, 'error') }
}
function resetCategory() {
  categoryForm.id = null
  categoryForm.code = ''
  categoryForm.name = ''
  categoryForm.color = '#2F7D59'
  categoryForm.pointsPerKg = 0
  categoryForm.description = ''
  categoryForm.sort = 99
}
function editCategory(c) {
  categoryForm.id = c.id
  categoryForm.code = c.code
  categoryForm.name = c.name
  categoryForm.color = c.color
  categoryForm.pointsPerKg = Number(c.pointsPerKg)
  categoryForm.description = c.description || ''
  categoryForm.sort = c.sort
}
async function saveCategory() {
  if (!categoryForm.code.trim() || !categoryForm.name.trim()) {
    toast('请填写分类编码和名称', 'error')
    return
  }
  try {
    const { id, ...body } = categoryForm
    if (id) await put(`/admin/categories/${id}`, body)
    else await post('/admin/categories', body)
    toast(categoryForm.id ? '分类已更新' : '分类已新增')
    await load()
    resetCategory()
  } catch (e) { toast(e.message, 'error') }
}
async function removeCategory() {
  try {
    await del(`/admin/categories/${deletingCategory.value.id}`)
    toast('分类已删除')
    deletingCategory.value = null
    await load()
  } catch (e) { toast(e.message, 'error') }
}
onMounted(load)
</script>

<template>
  <div class="admin-page">
    <div class="admin-toolbar">
      <div class="toolbar-left">
        <div class="search-inline"><Icon name="search" :size="17" /><input v-model="keyword" placeholder="搜索条目或别名" /></div>
        <span class="soft-count">{{ activeCount }} 条上架 / 共 {{ items.length }} 条</span>
      </div>
      <div class="toolbar-actions">
        <button class="btn btn-ghost btn-sm" type="button" @click="showCategories = true"><Icon name="settings" :size="15" /> 分类管理</button>
        <button class="btn btn-primary btn-sm" type="button" @click="openForm()"><Icon name="plus" :size="16" /> 新增条目</button>
      </div>
    </div>

    <div class="filter-chips">
      <button type="button" :class="{ active: !activeCategory }" @click="activeCategory = null">全部分类</button>
      <button v-for="c in categories" :key="c.id" type="button"
              :class="{ active: activeCategory === c.id }" @click="activeCategory = c.id">
        <i class="chip-dot" :style="{ background: c.color }" />{{ c.name }}
      </button>
    </div>

    <section class="panel">
      <div class="table-wrap">
        <table class="data-table">
          <thead><tr><th>条目</th><th>分类</th><th>别名</th><th>投放提示</th><th>状态</th><th class="right">操作</th></tr></thead>
          <tbody>
            <tr v-for="i in filtered" :key="i.id">
              <td><strong>{{ i.name }}</strong><div class="sub-text">查询 {{ i.searchCount }} 次</div></td>
              <td><span class="item-cat" :style="{ color: i.categoryColor, background: i.categoryColor + '12' }">{{ i.categoryName }}</span></td>
              <td class="muted">{{ i.alias || '—' }}</td>
              <td class="tips-cell">{{ i.tips || '—' }}</td>
              <td><span class="badge" :class="i.status === 1 ? 'badge-green' : 'badge-gray'"><i class="badge-dot" />{{ i.status === 1 ? '上架' : '下架' }}</span></td>
              <td class="right">
                <button class="icon-btn" type="button" title="编辑" @click="openForm(i)"><Icon name="edit" :size="17" /></button>
                <button class="icon-btn danger" type="button" title="下架" @click="deleteTarget = i"><Icon name="trash" :size="17" /></button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="!filtered.length" class="table-empty">没有匹配的条目</div>
      </div>
    </section>

    <Modal v-if="showForm" :title="editingId ? '编辑垃圾条目' : '新增垃圾条目'" width="520px" @close="showForm = false">
      <div class="form-grid">
        <label class="field full"><span>条目名称</span><input v-model.trim="form.name" maxlength="64" placeholder="例如：榴莲壳" /></label>
        <label class="field full"><span>所属分类</span>
          <select v-model.number="form.categoryId">
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
        </label>
        <label class="field full"><span>别名（逗号分隔）</span><input v-model.trim="form.alias" maxlength="120" placeholder="例如：榴莲皮,榴莲壳" /></label>
        <label class="field full"><span>投放提示</span><textarea v-model.trim="form.tips" class="textarea" rows="3" maxlength="300" /></label>
        <label class="check-line"><input v-model.number="form.status" type="checkbox" :true-value="1" :false-value="0" /> 上架展示</label>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="showForm = false">取消</button>
        <button class="btn btn-primary" type="button" @click="save">保存</button>
      </template>
    </Modal>

    <Modal v-if="deleteTarget" title="下架条目" width="400px" @close="deleteTarget = null">
      <p class="modal-text">确定下架“{{ deleteTarget.name }}”吗？这是逻辑删除，历史订单仍会保留快照。</p>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button>
        <button class="btn btn-danger" type="button" @click="remove">确认下架</button>
      </template>
    </Modal>

    <Modal v-if="showCategories" title="分类管理" width="620px" @close="showCategories = false">
      <div class="category-manage">
        <div class="category-manage-head">
          <span>现有分类</span>
          <button class="text-btn" type="button" @click="resetCategory"><Icon name="plus" :size="14" /> 新增分类</button>
        </div>
        <div v-for="c in categories" :key="c.id" class="category-manage-row">
          <span class="category-color" :style="{ background: c.color }" />
          <div class="category-manage-info">
            <strong>{{ c.name }}</strong>
            <small>{{ c.code }} · {{ Number(c.pointsPerKg) }} 积分/kg</small>
          </div>
          <button class="icon-btn" type="button" title="编辑" @click="editCategory(c)"><Icon name="edit" :size="16" /></button>
          <button class="icon-btn danger" type="button" title="删除" @click="deletingCategory = c"><Icon name="trash" :size="16" /></button>
        </div>
      </div>

      <div class="category-form">
        <h4>{{ categoryForm.id ? '编辑分类' : '新增分类' }}</h4>
        <div class="form-grid">
          <label class="field"><span>分类编码</span><input v-model.trim="categoryForm.code" maxlength="24" :disabled="!!categoryForm.id" placeholder="RECYCLE" /></label>
          <label class="field"><span>分类名称</span><input v-model.trim="categoryForm.name" maxlength="32" placeholder="可回收物" /></label>
          <label class="field"><span>主题色</span><input v-model.trim="categoryForm.color" type="color" class="color-input" /></label>
          <label class="field"><span>每公斤积分</span><input v-model.number="categoryForm.pointsPerKg" type="number" min="0" step="0.5" /></label>
          <label class="field"><span>排序</span><input v-model.number="categoryForm.sort" type="number" min="0" /></label>
          <label class="field full"><span>分类说明</span><input v-model.trim="categoryForm.description" maxlength="120" /></label>
        </div>
        <button class="btn btn-primary btn-sm align-right" type="button" @click="saveCategory">
          {{ categoryForm.id ? '保存修改' : '新增分类' }}
        </button>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="showCategories = false">关闭</button>
      </template>
    </Modal>

    <Modal v-if="deletingCategory" title="删除分类" width="400px" @close="deletingCategory = null">
      <p class="modal-text">确定删除“{{ deletingCategory.name }}”吗？分类下仍有上架条目时不能删除。</p>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="deletingCategory = null">取消</button>
        <button class="btn btn-danger" type="button" @click="removeCategory">确认删除</button>
      </template>
    </Modal>
  </div>
</template>
