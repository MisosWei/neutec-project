import type { RouteRecordRaw } from 'vue-router'

// 登入頁與 AdminLayout 立即載入
import AdminLayout from '@/views/AdminLayout.vue'
import LoginView from '@/views/auth/LoginView.vue'

/** 路由定義（路由守衛見 main-routes.ts） */
export const staticRoutes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: LoginView,
    meta: { requiresAuth: false },
  },
  {
    // AdminLayout 為登入後頁面的父路由，其下所有子路由皆需登入
    path: '/',
    component: AdminLayout,
    redirect: '/articles',
    meta: { requiresAuth: true },
    children: [
      {
        path: 'articles',
        name: 'article-list',
        // 延遲載入
        component: () => import('@/views/article/ArticleListView.vue'),
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    // 延遲載入
    component: () => import('@/views/error/NotFoundView.vue'),
  },
]
