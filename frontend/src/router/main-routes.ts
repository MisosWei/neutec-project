import { createRouter, createWebHistory, type Router, type RouterHistory } from 'vue-router'

import { RouteName } from '@/enums/route-name'
import { loginRoute, requiresAuth } from '@/router/session'
import { staticRoutes } from '@/router/static-routes'
import { useAuthStore } from '@/stores/auth'
import { useLoadingStore } from '@/stores/loading'
import { safeRedirect } from '@/utils/safe-redirect'

/** 建立 router 與路由守衛 */
export const createAppRouter = (history: RouterHistory): Router => {
  const router = createRouter({ history, routes: staticRoutes })

  router.beforeEach((to) => {
    useLoadingStore().show()
    const auth = useAuthStore()

    if (requiresAuth(to) && !auth.isLoggedIn) {
      return loginRoute(to.fullPath)
    }
    if (to.name === RouteName.LOGIN && auth.isLoggedIn) {
      return safeRedirect(to.query.redirect)
    }
  })

  router.afterEach(() => useLoadingStore().hide())
  router.onError(() => useLoadingStore().hide())

  return router
}

export default createAppRouter(createWebHistory(import.meta.env.BASE_URL))
