import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'

import { STORAGE_KEYS } from '@/consts/storage-keys'
import { useAuthStore } from '@/stores/auth'

import { createSession } from '../support/auth'

describe('auth store', () => {
  beforeEach(() => {
    localStorage.clear()
    setActivePinia(createPinia())
  })

  it('restores the session after reload', () => {
    const session = createSession()
    useAuthStore().setSession(session)
    setActivePinia(createPinia())

    const auth = useAuthStore()

    expect(auth.isLoggedIn).toBe(true)
    expect(auth.token).toBe(session.accessToken)
    expect(auth.user).toEqual(session.user)
  })

  it('clears the session', () => {
    const auth = useAuthStore()
    auth.setSession(createSession())

    auth.clearSession()

    expect(auth.isLoggedIn).toBe(false)
    expect(localStorage.getItem(STORAGE_KEYS.AUTH)).toBeNull()
  })

  it.each([
    '{broken',
    'null',
    '[]',
    '"x"',
    '{"accessToken":"t"}',
    '{"accessToken":"t","user":{}}',
    '{"accessToken":"t","user":{"id":1,"email":"a","displayName":"a","role":"X"}}',
  ])('treats corrupted storage %s as logged out', (value) => {
    localStorage.setItem(STORAGE_KEYS.AUTH, value)

    expect(useAuthStore().isLoggedIn).toBe(false)
  })
})
