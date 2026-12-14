import type { RouteRecordRaw } from 'vue-router'

import { ROUTE_PATHS } from '@/consts/route-paths'
import { RouteName } from '@/enums/route-name'
// 登入頁與 AdminLayout 立即載入
import AdminLayout from '@/views/AdminLayout.vue'
import LoginView from '@/views/auth/LoginView.vue'

/** 路由定義（路由守衛見 main-routes.ts） */
export const staticRoutes: RouteRecordRaw[] = [
  {
    path: ROUTE_PATHS.LOGIN,
    name: RouteName.LOGIN,
    component: LoginView,
    meta: { requiresAuth: false },
  },
  {
    // AdminLayout 為登入後頁面的父路由，其下所有子路由皆需登入；首頁由路由守衛導向選單的第一個頁面
    path: ROUTE_PATHS.HOME,
    name: RouteName.HOME,
    component: AdminLayout,
    meta: { requiresAuth: true },
    children: [
      {
        path: ROUTE_PATHS.ARTICLES,
        name: RouteName.ARTICLE_LIST,
        // 延遲載入
        component: () => import('@/views/article/ArticleListView.vue'),
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: RouteName.NOT_FOUND,
    // 延遲載入
    component: () => import('@/views/error/NotFoundView.vue'),
  },
]
