import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import type { MenuItem } from '@/api/types/menu'
import { getMenus } from '@/services/menu-service'
import { useAuthStore } from '@/stores/auth'

/** 目前使用者的選單 */
export const useMenuStore = defineStore('menu', () => {
  const items = ref<MenuItem[]>([])
  /** 選單所屬的使用者 ID */
  const ownerId = ref<number>()

  /** 第一個頁面的路徑，沒有選單時為 undefined */
  const firstPath = computed(() => items.value[0]?.path)

  /** 取得選單；已取得目前使用者的選單時不重複查詢 */
  const load = async () => {
    const userId = useAuthStore().user?.id
    if (ownerId.value === userId) {
      return
    }
    items.value = await getMenus()
    ownerId.value = userId
  }

  return { items, firstPath, load }
})
