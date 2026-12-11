import 'vue-router'

export {}

declare module 'vue-router' {
  interface RouteMeta {
    /** 是否需要登入 */
    requiresAuth?: boolean
  }
}
