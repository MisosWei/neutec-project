import { defineStore } from 'pinia'
import { ref } from 'vue'

/** 換頁時的全域 loading */
export const useLoadingStore = defineStore('loading', () => {
  const visible = ref(false)

  const show = () => {
    visible.value = true
  }

  const hide = () => {
    visible.value = false
  }

  return { visible, show, hide }
})
