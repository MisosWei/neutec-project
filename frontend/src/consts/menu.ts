import { Document } from '@element-plus/icons-vue'
import type { Component } from 'vue'

import { ROUTE_PATHS } from '@/consts/route-paths'

interface MenuItem {
  path: string
  title: string
  icon: Component
}

/** 側邊選單 */
export const MENU_ITEMS: MenuItem[] = [
  { path: ROUTE_PATHS.ARTICLES, title: '文章管理', icon: Document },
]
