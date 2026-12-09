/**
 * 文件：frontend/src/router/index.js
 * 所属模块：前端路由配置
 * 主要职责：前端路由表，定义页面路径和访问守卫
 * 维护说明：注释解释文件边界和核心意图，具体业务规则以方法、组件和主文档说明为准。
 * INSPIRE_FILE_HEADER
 */
import {createRouter, createWebHashHistory} from 'vue-router'
import NProgress from 'nprogress'
import {ElMessageBox} from 'element-plus'
import 'nprogress/nprogress.css'
import {pinia} from '@/stores'
import {useAuthStore} from '@/stores/auth'
import Index from '@/pages/index.vue'

// 路由级进度条：切换页面时给一个即时反馈（配合路由懒加载）
NProgress.configure({ showSpinner: false, trickleSpeed: 120, minimum: 0.12 })
const Search = () => import('@/pages/Search.vue')
const InspireDetail = () => import('@/pages/InspireDetail.vue')
const Personal = () => import('@/pages/Personal.vue')
const Following = () => import('@/pages/Following.vue')
const Login = () => import('@/pages/Login.vue')
const Register = () => import('@/pages/Register.vue')
const Create = () => import('@/pages/Create.vue')
const ForgotPassword = () => import('@/pages/ForgotPassword.vue')
const ResetPasswordPage = () => import('@/pages/ResetPassword.vue')
const AdminLogin = () => import('@/pages/admin/AdminLogin.vue')
const AdminLayout = () => import('@/pages/admin/AdminLayout.vue')
const AdminDashboard = () => import('@/pages/admin/AdminDashboard.vue')
const AdminInspire = () => import('@/pages/admin/AdminInspire.vue')
const AdminUser = () => import('@/pages/admin/AdminUser.vue')
const AdminConfig = () => import('@/pages/admin/AdminConfig.vue')
const AdminCategory = () => import('@/pages/admin/AdminCategory.vue')
const AdminWordCloud = () => import('@/pages/admin/AdminWordCloud.vue')
const AdminSupportTicket = () => import('@/pages/admin/AdminSupportTicket.vue')
const AdminRecommend = () => import('@/pages/admin/AdminRecommend.vue')
const AdminOps = () => import('@/pages/admin/AdminOps.vue')
const NotFound = () => import('@/pages/NotFound.vue')
const Notifications = () => import("@/pages/Notifications.vue")
const Forbidden = () => import('@/pages/Forbidden.vue')
	const ServerError = () => import('@/pages/ServerError.vue')
	const Collections = () => import('@/pages/Collections.vue')
const Messages = () => import('@/pages/Messages.vue')
const RagAssistant = () => import('@/pages/RagAssistant.vue')
const WorldSeed = () => import('@/pages/WorldSeed.vue')

const routes = [
  { path: '/', name: 'Index', component: Index },
  { path: '/search', name: 'Search', component: Search },
  { path: '/rag', name: 'RagAssistant', component: RagAssistant, meta: { needLogin: true } },
  { path: '/world', name: 'WorldSeed', component: WorldSeed },
  { path: '/detail/:id', name: 'InspireDetail', component: InspireDetail },
  { path: '/series/manage', name: 'SeriesManage', component: () => import('@/pages/SeriesManage.vue'), meta: { needLogin: true } },
  { path: '/series/:id', name: 'Series', component: () => import('@/pages/Series.vue') },
  { path: '/personal', name: 'Personal', component: Personal, meta: { needLogin: true } },
  { path: '/following', name: 'Following', component: Following, meta: { needLogin: true } },
  { path: '/notifications', name: 'Notifications', component: Notifications, meta: { needLogin: true } },
  { path: '/collections', name: 'Collections', component: Collections, meta: { needLogin: true } },
  { path: '/messages', name: 'Messages', component: Messages, meta: { needLogin: true, fixedViewport: true } },
  { path: '/login', name: 'Login', component: Login },
  { path: '/register', name: 'Register', component: Register },
  { path: '/create', name: 'Create', component: Create, meta: { needLogin: true } },
  { path: '/edit/:id', name: 'Edit', component: Create, meta: { needLogin: true } },
  { path: '/forgot-password', name: 'ForgotPassword', component: ForgotPassword },
  { path: '/reset-password', name: 'ResetPassword', component: ResetPasswordPage },
  { path: '/admin/login', name: 'AdminLogin', component: AdminLogin, meta: { deviceShell: false } },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { needAdmin: true, deviceShell: false },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', component: AdminDashboard },
      { path: 'inspire', component: AdminInspire },
      { path: 'user', component: AdminUser },
      { path: 'category', component: AdminCategory },
      { path: 'word-cloud', component: AdminWordCloud },
      { path: 'support-ticket', component: AdminSupportTicket },
      { path: 'recommend', component: AdminRecommend },
      { path: 'ops', component: AdminOps },
      { path: 'config', component: AdminConfig },
    ]
  },
  { path: "/403", name: "Forbidden", component: Forbidden },
  { path: "/500", redirect: "/" },
  { path: "/:pathMatch(.*)*", name: "NotFound", component: NotFound }
]
const router = createRouter({
  // 方案A：hash 路由，URL 形如 /#/login，静态托管(GitHub Pages)无需 SPA 兜底，彻底消除 404
  history: createWebHashHistory(),
  routes,
  scrollBehavior() { return { top: 0, behavior: 'smooth' } }
})
router.beforeEach(async (to, from, next) => {
  NProgress.start()
  // 方案C：读取全局登录态 store（启动时已从 sessionStorage 同步，零延迟）
  const auth = useAuthStore(pinia)
  auth.init()
  const adminToken = sessionStorage.getItem('adminToken')
  if (to.meta.needLogin && !auth.isLogin) {
    try {
      await ElMessageBox.confirm('请先登录，是否前往登录页？', '请登录', {
        confirmButtonText: '前往登录',
        cancelButtonText: '暂不登录',
        type: 'warning',
        closeOnClickModal: false,
        closeOnPressEscape: true
      })
      sessionStorage.setItem('redirectPath', to.fullPath)
      next('/login')
    } catch {
      NProgress.done()
      next(false)
    }
  }
  else if (to.meta.needAdmin && !adminToken) next('/admin/login')
  else next()
})
router.afterEach(() => { NProgress.done() })
// 懒加载 chunk 拉取失败等异常也要收掉进度条，避免一直卡在加载态
router.onError(() => { NProgress.done() })

export default router
