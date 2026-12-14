import { onScopeDispose, readonly, ref, toValue, watch, type MaybeRefOrGetter } from 'vue'

/** 載入超過此時間才顯示（毫秒） */
export const LOADING_SHOW_DELAY = 200
/** 載入結束後持續顯示的時間（毫秒），期間再次載入時不中斷 */
export const LOADING_HIDE_DELAY = 300

/** 將載入狀態轉為不會快速閃爍的顯示狀態 */
export const useSmoothLoading = (loading: MaybeRefOrGetter<boolean>) => {
  const visible = ref(false)
  let timer: ReturnType<typeof setTimeout> | undefined

  watch(
    () => toValue(loading),
    (isLoading) => {
      clearTimeout(timer)
      if (isLoading !== visible.value) {
        timer = setTimeout(
          () => (visible.value = isLoading),
          isLoading ? LOADING_SHOW_DELAY : LOADING_HIDE_DELAY,
        )
      }
    },
    { immediate: true, flush: 'sync' },
  )
  onScopeDispose(() => clearTimeout(timer))

  return readonly(visible)
}
