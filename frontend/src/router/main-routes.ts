import { watch } from 'vue'
import {
  createRouter,
  createWebHistory,
  type RouteLocationNormalized,
  type Router,
  type RouterHistory,
} from 'vue-router'

import { STORAGE_KEYS } from '@/consts/storage-keys'
import { RouteName } from '@/enums/route-name'
import { staticRoutes } from '@/router/static-routes'
import { useAuthStore } from '@/stores/auth'
import { useLoadingStore } from '@/stores/loading'
import { useMenuStore } from '@/stores/menu'
import { safeRedirect } from '@/utils/safe-redirect'

/** 路由或其父路由是否需要登入 */
const requiresAuth = (route: RouteLocationNormalized): boolean =>
  route.matched.some((record) => record.meta.requiresAuth)

/** 登入頁的路由，登入後回到 path */
const loginRoute = (path: string) => ({ name: RouteName.LOGIN, query: { redirect: path } })

/** 建立 router 與路由守衛 */
export const createAppRouter = (history: RouterHistory): Router => {
  const router = createRouter({ history, routes: staticRoutes })
  let finishLoading = () => {}

  router.beforeEach(async (to) => {
    finishLoading()
    finishLoading = useLoadingStore().start()
    const auth = useAuthStore()

    if (to.name === RouteName.LOGIN && auth.isLoggedIn) {
      return safeRedirect(to.query.redirect)
    }
    if (!requiresAuth(to)) {
      return
    }
    if (!auth.isLoggedIn) {
      return loginRoute(to.fullPath)
    }
    const menu = useMenuStore()
    await menu.load()
    // 首頁導向選單的第一個頁面
    if (to.name === RouteName.HOME && menu.firstPath) {
      return menu.firstPath
    }
  })

  router.afterEach(() => finishLoading())
  router.onError(() => finishLoading())

  return router
}

/** 登入狀態改變時導頁：登出或登入失效時前往登入頁，其他分頁登入時離開登入頁 */
export const followSession = (router: Router) => {
  const auth = useAuthStore()

  watch(
    () => auth.isLoggedIn,
    (isLoggedIn) => {
      const route = router.currentRoute.value
      if (!isLoggedIn && requiresAuth(route)) {
        void router.push(loginRoute(route.fullPath))
      }
    },
    { flush: 'sync' },
  )

  // 其他分頁登入或登出
  window.addEventListener('storage', (event) => {
    if (event.key !== null && event.key !== STORAGE_KEYS.AUTH) {
      return
    }
    auth.syncFromStorage()
    const route = router.currentRoute.value
    if (auth.isLoggedIn && route.name === RouteName.LOGIN) {
      void router.replace(safeRedirect(route.query.redirect))
    }
  })
}

export default createAppRouter(createWebHistory(import.meta.env.BASE_URL))
