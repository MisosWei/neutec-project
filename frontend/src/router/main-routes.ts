import { createRouter, createWebHistory } from 'vue-router'

import { staticRoutes } from '@/router/static-routes'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: staticRoutes,
})

router.beforeEach(() => {
  // TODO: 路由守衛
  // - to.matched.some((r) => r.meta.requiresAuth) 且未登入時，導向 /login 並帶 redirect 參數
  // - JWT 過期時清除登入狀態並導向 /login
  // - 已登入者進入 /login 時導向文章列表
})

export default router
