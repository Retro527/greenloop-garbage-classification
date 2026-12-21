import { createRouter, createWebHistory } from 'vue-router'
import { state, roleHome } from './store'
import Login from './views/Login.vue'
import MobileLayout from './components/MobileLayout.vue'
import AdminLayout from './components/AdminLayout.vue'
import UserHome from './views/UserHome.vue'
import OrderCreate from './views/OrderCreate.vue'
import UserOrders from './views/UserOrders.vue'
import Mall from './views/Mall.vue'
import Messages from './views/Messages.vue'
import Profile from './views/Profile.vue'
import RecyclerHall from './views/RecyclerHall.vue'
import RecyclerOrders from './views/RecyclerOrders.vue'
import AdminDashboard from './views/AdminDashboard.vue'
import AdminItems from './views/AdminItems.vue'
import AdminOrders from './views/AdminOrders.vue'
import AdminUsers from './views/AdminUsers.vue'
import AdminProducts from './views/AdminProducts.vue'

const routes = [
  { path: '/', redirect: '/u/login' },
  { path: '/u/login', component: Login, meta: { guest: true } },
  { path: '/r/login', component: Login, meta: { guest: true } },
  { path: '/admin/login', component: Login, meta: { guest: true } },
  {
    path: '/u',
    component: MobileLayout,
    meta: { role: 'USER' },
    children: [
      { path: '', redirect: '/u/home' },
      { path: 'home', component: UserHome, meta: { title: '首页' } },
      { path: 'order/new', component: OrderCreate, meta: { title: '预约回收' } },
      { path: 'orders', component: UserOrders, meta: { title: '我的订单' } },
      { path: 'mall', component: Mall, meta: { title: '积分商城' } },
      { path: 'messages', component: Messages, meta: { title: '消息' } },
      { path: 'profile', component: Profile, meta: { title: '我的' } }
    ]
  },
  {
    path: '/r',
    component: MobileLayout,
    meta: { role: 'RECYCLER' },
    children: [
      { path: '', redirect: '/r/hall' },
      { path: 'hall', component: RecyclerHall, meta: { title: '接单大厅' } },
      { path: 'orders', component: RecyclerOrders, meta: { title: '我的订单' } },
      { path: 'messages', component: Messages, meta: { title: '消息' } },
      { path: 'profile', component: Profile, meta: { title: '我的' } }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { role: 'ADMIN' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', component: AdminDashboard, meta: { title: '数据看板' } },
      { path: 'items', component: AdminItems, meta: { title: '分类知识库' } },
      { path: 'orders', component: AdminOrders, meta: { title: '回收订单' } },
      { path: 'users', component: AdminUsers, meta: { title: '用户管理' } },
      { path: 'products', component: AdminProducts, meta: { title: '积分商品' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/u/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() { return { top: 0 } }
})

router.beforeEach((to) => {
  const requiredRole = to.meta.role
  if (to.meta.guest) {
    if (state.token && state.user) return roleHome[state.user.role] || '/u/home'
    return true
  }
  if (requiredRole) {
    if (!state.token || !state.user) {
      const prefix = requiredRole === 'RECYCLER' ? 'r' : requiredRole === 'ADMIN' ? 'admin' : 'u'
      return `/${prefix}/login`
    }
    if (state.user.role !== requiredRole) {
      return roleHome[state.user.role] || '/u/home'
    }
  }
  return true
})

export default router
