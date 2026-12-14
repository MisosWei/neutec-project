import type { MenuItem } from '@/api/types/menu'
import { MENU_ITEMS } from '@/consts/menu'

/**
 * 取得目前使用者的選單
 *
 * TODO: 串接後端的選單 API
 */
export const getMenus = async (): Promise<MenuItem[]> => MENU_ITEMS
