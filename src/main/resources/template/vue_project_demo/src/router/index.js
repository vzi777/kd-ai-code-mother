import { createRouter, createWebHashHistory } from 'vue-router'
import Home from '../pages/Home.vue'

// 基础路由配置（AI 可扩展更多路由）
const routes = [
  {
    path: '/',
    name: 'Home',
    component: Home,
    meta: { title: '首页' }
  },
  // 404 页面（基础模板预留）
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 路由守卫：设置页面标题
router.beforeEach((to, from, next) => {
  if (to.meta.title) {
    document.title = `${to.meta.title} | Vue3 通用模板`
  }
  next()
})

export default router