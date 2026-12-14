import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'

import { useLoadingStore } from '@/stores/loading'

describe('loading store', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('counts overlapping loads and ignores repeated finishes', () => {
    const loading = useLoadingStore()
    const finishFirst = loading.start()
    const finishSecond = loading.start()

    finishFirst()
    finishFirst()
    expect(loading.pending).toBe(1)

    finishSecond()
    expect(loading.pending).toBe(0)
  })
})
