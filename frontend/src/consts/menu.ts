import type { MenuItem } from '@/api/types/menu'
import { ROUTE_PATHS } from '@/consts/route-paths'

/** 側邊選單 */
export const MENU_ITEMS: MenuItem[] = [
  { path: ROUTE_PATHS.ARTICLES, title: '文章管理', icon: 'document' },
]
