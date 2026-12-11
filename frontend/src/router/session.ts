import type { RouteLocationNormalized, Router } from 'vue-router'

import { STORAGE_KEYS } from '@/consts/storage-keys'
import { ErrorCode } from '@/enums/error-code'
import { RouteName } from '@/enums/route-name'
import { onSessionInvalid } from '@/services/http/session-invalid'
import { useAuthStore } from '@/stores/auth'
import { safeRedirect } from '@/utils/safe-redirect'

export const requiresAuth = (route: RouteLocationNormalized): boolean => {
  return route.matched.some((record) => record.meta.requiresAuth)
}

/** 登入頁的路由，登入後回到 path */
export const loginRoute = (path: string) => {
  return { name: RouteName.LOGIN, query: { redirect: path } }
}

/** 處理 API 回報的登入失效，以及其他分頁的登入與登出 */
export const setupSession = (router: Router) => {
  const auth = useAuthStore()

  onSessionInvalid((code) => {
    const invalidToken = auth.token
    auth.syncFromStorage()
    // 其他分頁已重新登入，採用新的登入狀態
    if (auth.isLoggedIn && auth.token !== invalidToken) {
      return
    }
    auth.clearSession()
    if (code === ErrorCode.TOKEN_EXPIRED) {
      ElMessage.warning('登入已逾時，請重新登入')
    }
    leaveProtectedPage(router)
  })

  window.addEventListener('storage', (event) => {
    if (event.key !== null && event.key !== STORAGE_KEYS.AUTH) {
      return
    }
    auth.syncFromStorage()
    const route = router.currentRoute.value
    if (!auth.isLoggedIn) {
      leaveProtectedPage(router)
    } else if (route.name === RouteName.LOGIN) {
      void router.replace(safeRedirect(route.query.redirect))
    }
  })
}

const leaveProtectedPage = (router: Router) => {
  const route = router.currentRoute.value
  if (requiresAuth(route)) {
    void router.push(loginRoute(route.fullPath))
  }
}
