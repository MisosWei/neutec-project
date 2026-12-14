import { defineStore } from 'pinia'
import { ref } from 'vue'

import { useSmoothLoading } from '@/composables/use-smooth-loading'

/** 全域 loading，換頁與呼叫 API 期間顯示 */
export const useLoadingStore = defineStore('loading', () => {
  /** 進行中的數量 */
  const pending = ref(0)
  const visible = useSmoothLoading(() => pending.value > 0)

  /** 開始載入，回傳結束時呼叫的函式；重複呼叫只計算一次 */
  const start = () => {
    let active = true
    pending.value++
    return () => {
      if (active) {
        active = false
        pending.value--
      }
    }
  }

  return { pending, visible, start }
})
