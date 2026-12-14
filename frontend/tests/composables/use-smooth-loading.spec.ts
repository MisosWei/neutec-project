import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { effectScope, ref, type EffectScope, type Ref } from 'vue'

import {
  LOADING_HIDE_DELAY,
  LOADING_SHOW_DELAY,
  useSmoothLoading,
} from '@/composables/use-smooth-loading'

describe('useSmoothLoading', () => {
  let scope: EffectScope
  let loading: Ref<boolean>
  let visible: Readonly<Ref<boolean>>

  beforeEach(() => {
    vi.useFakeTimers()
    scope = effectScope()
    loading = ref(false)
    visible = scope.run(() => useSmoothLoading(loading))!
  })
  afterEach(() => {
    scope.stop()
    vi.useRealTimers()
  })

  it('never shows for consecutive fast loads', () => {
    for (let i = 0; i < 5; i++) {
      loading.value = true
      vi.advanceTimersByTime(LOADING_SHOW_DELAY - 1)
      loading.value = false
      vi.advanceTimersByTime(10)
      expect(visible.value).toBe(false)
    }
  })

  it('stays visible between consecutive loads', () => {
    loading.value = true
    vi.advanceTimersByTime(LOADING_SHOW_DELAY)
    expect(visible.value).toBe(true)

    loading.value = false
    vi.advanceTimersByTime(LOADING_HIDE_DELAY - 1)
    loading.value = true
    vi.advanceTimersByTime(LOADING_HIDE_DELAY * 2)
    expect(visible.value).toBe(true)

    loading.value = false
    vi.advanceTimersByTime(LOADING_HIDE_DELAY)
    expect(visible.value).toBe(false)
  })
})
