import { createRouter, createWebHistory } from 'vue-router'
import { watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuth } from '../stores/auth'
import { me } from '../api/user'
import { ApiError, messageOf } from '../utils/request'
import FrontLayout from '../layouts/FrontLayout.vue'

const authPage = () => import('../views/auth/AuthPage.vue')
const errorPage = () => import('../views/error/ErrorPage.vue')
const router = createRouter({
  history: createWebHistory(),
  scrollBehavior:()=>({top:0}),
  routes: [
    { path: '/', component: FrontLayout, children: [
      { path: '', name:'Home', component:()=>import('../views/store/Home.vue') },
      { path:'products', component:()=>import('../views/store/ProductList.vue') },
      { path:'products/:id(\\d+)', component:()=>import('../views/store/ProductDetail.vue') },
      { path:'cart', name:'Cart', meta:{ buyer:true }, component:()=>import('../views/user/Cart.vue') },
      { path:'checkout', name:'Checkout', meta:{ buyer:true }, component:()=>import('../views/user/Checkout.vue') },
      { path:'orders', name:'Orders', meta:{ buyer:true }, component:()=>import('../components/OrderList.vue') },
      { path:'orders/:id(\\d+)', name:'OrderDetail', meta:{ buyer:true }, component:()=>import('../components/OrderDetail.vue') },
      { path:'favorites', meta:{ buyer:true }, component:()=>import('../views/user/Favorites.vue') },
      { path: 'login', name: 'Login', component: authPage },
      { path: 'register', name: 'Register', component: authPage },
      { path: 'admin/login', name: 'AdminLogin', component: authPage },
      { path: 'profile', name: 'Profile', component: () => import('../views/user/Profile.vue'), meta: { login: true } },
      { path: '403', name: 'Forbidden', component: errorPage },
      { path: ':pathMatch(.*)*', name: 'NotFound', component: errorPage },
    ] },
    { path: '/admin', component: () => import('../layouts/AdminLayout.vue'),
      redirect: '/admin/users', meta: { admin: true }, children: [
        { path:'orders', name:'OrderAdmin', component:()=>import('../components/OrderList.vue') },
        { path:'orders/:id(\\d+)', name:'OrderAdminDetail', component:()=>import('../components/OrderDetail.vue') },
        { path:'statistics/sales', name:'MonthlySales', component:()=>import('../views/admin/MonthlySales.vue') },
        { path:'statistics/categories', name:'CategoryOrders', component:()=>import('../views/admin/CategoryOrders.vue') },
        { path:'categories', component:()=>import('../views/admin/CategoryAdmin.vue') },
        { path:'products', component:()=>import('../views/admin/ProductAdmin.vue') },
        { path: 'users', name: 'UserAdmin', component: () => import('../views/admin/UserAdmin.vue') },
      ] },
  ],
})

let watching = false
router.beforeEach(async to => {
  const auth = useAuth()
  const loginPage = to.meta.admin || sessionStorage.getItem('role') === 'ADMIN' ? '/admin/login' : '/login'
  // 刷新时先向服务端确认身份，缓存的角色仅用于选择登录入口。
  if (auth.token && !auth.user) {
    try { auth.user = await me() }
    catch (e) {
      ElMessage.error(messageOf(e))
      if (e instanceof ApiError && e.code === 40301) return to.path === '/403' || '/403'
      if (to.path !== loginPage) return loginPage
      return true
    }
  }
  if (!watching) {
    watching = true
    watch(() => auth.user, (user, previous) => {
      if (previous && !user) void router.replace(previous.role === 'ADMIN' ? '/admin/login' : '/login')
    })
  }
  if (to.meta.buyer && !auth.user) return {path:'/login',query:{redirect:to.fullPath}}
  if (to.meta.buyer && auth.user?.role !== 'USER') return '/403'
  if (auth.user && ['Login', 'Register', 'AdminLogin'].includes(String(to.name))) {
    return auth.user.role === 'ADMIN' ? '/admin/users' : '/profile'
  }
  if ((to.meta.login || to.meta.admin) && !auth.user) return loginPage
  if (to.meta.admin && auth.user?.role !== 'ADMIN') return '/403'
})
export default router
