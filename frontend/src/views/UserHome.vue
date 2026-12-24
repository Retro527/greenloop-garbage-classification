<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import Modal from '../components/Modal.vue'
import EmptyState from '../components/EmptyState.vue'
import { get } from '../api'
import { state, toast } from '../store'

const router = useRouter()
const categories = ref([])
const items = ref([])
const points = ref({ balance: 0, totalEarned: 0, totalSpent: 0 })
const keyword = ref('')
const activeCategory = ref(null)
const selected = ref(null)
const loading = ref(false)

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 11) return '早上好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const visibleItems = computed(() => {
  const list = items.value
  return keyword.value || activeCategory.value ? list.slice(0, 30) : list.slice(0, 8)
})

const categoryIcon = (key) => ({
  RECYCLE: 'recycle', HAZARDOUS: 'spark', KITCHEN: 'leaf', OTHER: 'trash',
  '可回收物': 'recycle', '有害垃圾': 'spark', '厨余垃圾': 'leaf', '其他垃圾': 'trash'
}[key] || 'leaf')

let timer = null
function scheduleLoad() {
  if (timer) clearTimeout(timer)
  timer = setTimeout(loadItems, 260)
}

async function loadCategories() {
  try { categories.value = await get('/categories') } catch (e) { toast(e.message, 'error') }
}
async function loadItems() {
  loading.value = true
  try {
    const params = new URLSearchParams()
    if (keyword.value.trim()) params.set('keyword', keyword.value.trim())
    if (activeCategory.value) params.set('categoryId', activeCategory.value)
    items.value = await get(`/items?${params.toString()}`)
  } catch (e) {
    toast(e.message, 'error')
  } finally {
    loading.value = false
  }
}
async function loadPoints() {
  try { points.value = await get('/points/account') } catch (e) { /* ignore */ }
}

function pickCategory(id) {
  activeCategory.value = activeCategory.value === id ? null : id
}
function orderNow(item) {
  selected.value = null
  router.push({ path: '/u/order/new', query: { itemId: item.id } })
}
function onMessage() { loadPoints() }

onMounted(async () => {
  await Promise.all([loadCategories(), loadItems(), loadPoints()])
  window.addEventListener('gl-message', onMessage)
})
onUnmounted(() => window.removeEventListener('gl-message', onMessage))
watch(keyword, scheduleLoad)
watch(activeCategory, loadItems)
</script>

<template>
  <div class="home-view">
    <section class="hero-card">
      <div class="hero-top">
        <div>
          <p class="hero-greet">{{ greeting }}，{{ state.user?.nickname }}</p>
          <h2>今天，也让一件旧物<br />回到它该去的地方。</h2>
        </div>
        <div class="points-chip">
          <span class="points-leaf"><Icon name="leaf" :size="16" /></span>
          <div><small>环保积分</small><strong>{{ points.balance }}</strong></div>
        </div>
      </div>

      <div class="search-box">
        <Icon name="search" :size="19" />
        <input v-model="keyword" placeholder="搜索：奶茶杯、榴莲壳、旧衣服…" aria-label="搜索垃圾品类" />
        <button v-if="keyword" class="search-clear" type="button" @click="keyword = ''">
          <Icon name="x" :size="15" />
        </button>
      </div>

      <div class="hero-tip">
        <Icon name="spark" :size="15" />
        <span>不确定怎么分？输入物品名称，绿循帮你查。</span>
      </div>
    </section>

    <section class="quick-grid">
      <router-link to="/u/order/new" class="quick-card">
        <span class="quick-icon green"><Icon name="calendar" :size="20" /></span>
        <strong>预约回收</strong><small>上门收可回收物</small>
      </router-link>
      <router-link to="/u/orders" class="quick-card">
        <span class="quick-icon blue"><Icon name="clipboard" :size="20" /></span>
        <strong>我的订单</strong><small>跟踪回收进度</small>
      </router-link>
      <router-link to="/u/mall" class="quick-card">
        <span class="quick-icon amber"><Icon name="gift" :size="20" /></span>
        <strong>积分商城</strong><small>把积分换成好物</small>
      </router-link>
      <router-link to="/u/messages" class="quick-card">
        <span class="quick-icon purple"><Icon name="bell" :size="20" /></span>
        <strong>消息中心</strong><small>{{ state.unread > 0 ? `${state.unread} 条未读` : '订单动态在这里' }}</small>
      </router-link>
    </section>

    <section class="section">
      <div class="section-head">
        <div><p class="eyebrow">SORT GUIDE</p><h3>四分类，一眼看懂</h3></div>
      </div>
      <div class="category-grid">
        <button v-for="c in categories" :key="c.id" class="category-card"
                :class="{ active: activeCategory === c.id }" type="button"
                :style="{ '--cat': c.color }" @click="pickCategory(c.id)">
          <span class="cat-icon" :style="{ background: c.color + '18', color: c.color }">
            <Icon :name="categoryIcon(c.code)" :size="22" />
          </span>
          <span class="cat-info">
            <strong>{{ c.name }}</strong>
            <small>{{ Number(c.pointsPerKg) > 0 ? `${Number(c.pointsPerKg)} 积分/kg` : '环保投放' }}</small>
          </span>
          <Icon name="arrow" :size="15" class="cat-arrow" />
        </button>
      </div>
    </section>

    <section class="section">
      <div class="section-head">
        <div>
          <p class="eyebrow">{{ keyword ? 'SEARCH RESULT' : 'POPULAR' }}</p>
          <h3>{{ keyword ? `“${keyword}” 的查询结果` : activeCategory ? '该分类下的物品' : '大家都在查' }}</h3>
        </div>
        <button v-if="activeCategory || keyword" class="text-btn" type="button" @click="keyword = ''; activeCategory = null">清除筛选</button>
      </div>

      <div v-if="loading" class="skeleton-list">
        <div v-for="i in 3" :key="i" class="skeleton-row" />
      </div>
      <div v-else-if="visibleItems.length" class="item-list">
        <button v-for="item in visibleItems" :key="item.id" class="item-row" type="button" @click="selected = item">
          <span class="item-dot" :style="{ background: item.categoryColor }" />
          <span class="item-main">
            <strong>{{ item.name }}</strong>
            <small>{{ item.tips || '点击查看投放提示' }}</small>
          </span>
          <span class="item-cat" :style="{ color: item.categoryColor, background: item.categoryColor + '12' }">{{ item.categoryName }}</span>
          <Icon name="arrow" :size="15" class="item-arrow" />
        </button>
      </div>
      <EmptyState v-else icon="search" title="没有找到这个物品"
                  text="换一个叫法试试，或直接预约回收，让回收员帮你判断。">
        <button class="btn btn-soft btn-sm" type="button" @click="keyword = ''; activeCategory = null">看看热门条目</button>
      </EmptyState>
    </section>

    <section class="eco-banner">
      <div class="eco-blob" />
      <span class="eco-icon"><Icon name="leaf" :size="26" /></span>
      <div>
        <p class="eyebrow light">TODAY'S TIP</p>
        <h3>纸箱压扁再投放，回收车能多装 30%。</h3>
        <p>一个小小的动作，能让回收效率更高。</p>
      </div>
    </section>

    <Modal v-if="selected" :title="selected.name" width="440px" @close="selected = null">
      <div class="item-detail">
        <div class="detail-top">
          <span class="cat-icon big" :style="{ background: selected.categoryColor + '18', color: selected.categoryColor }">
            <Icon :name="categoryIcon(selected.categoryName)" :size="26" />
          </span>
          <div>
            <span class="item-cat" :style="{ color: selected.categoryColor, background: selected.categoryColor + '12' }">{{ selected.categoryName }}</span>
            <h4>{{ selected.name }}</h4>
            <p v-if="selected.alias" class="muted">别名：{{ selected.alias }}</p>
          </div>
        </div>
        <div class="detail-tip">
          <strong>投放提示</strong>
          <p>{{ selected.tips || '暂未补充提示，请参考当地分类指南。' }}</p>
        </div>
        <div class="detail-meta">
          <span><Icon name="search" :size="14" /> 被查询 {{ selected.searchCount || 0 }} 次</span>
          <span><Icon name="leaf" :size="14" /> 正确分类，就是环保</span>
        </div>
      </div>
      <template #footer>
        <button class="btn btn-ghost" type="button" @click="selected = null">再查一个</button>
        <button class="btn btn-primary" type="button" @click="orderNow(selected)">预约上门回收 <Icon name="arrow" :size="16" /></button>
      </template>
    </Modal>
  </div>
</template>
