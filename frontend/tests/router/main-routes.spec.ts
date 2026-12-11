import { flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import { createMemoryHistory, type Router } from 'vue-router'

import { STORAGE_KEYS } from '@/consts/storage-keys'
import { ErrorCode } from '@/enums/error-code'
import { createAppRouter } from '@/router/main-routes'
import { setupSession } from '@/router/session'
import { notifySessionInvalid } from '@/services/http/session-invalid'
import { useAuthStore } from '@/stores/auth'
import { useLoadingStore } from '@/stores/loading'

import { createSession } from '../support/auth'

describe('router', () => {
  let router: Router

  beforeEach(() => {
    localStorage.clear()
    document.body.innerHTML = ''
    setActivePinia(createPinia())
    router = createAppRouter(createMemoryHistory())
  })

  it('redirects to login and remembers the path when logged out', async () => {
    await router.push('/articles?page=2')

    expect(router.currentRoute.value.name).toBe('login')
    expect(router.currentRoute.value.query.redirect).toBe('/articles?page=2')
  })

  it('opens the article list from the root path when logged in', async () => {
    useAuthStore().setSession(createSession())

    await router.push('/')

    expect(router.currentRoute.value.fullPath).toBe('/articles')
    expect(useLoadingStore().visible).toBe(false)
  })

  it('leaves the login page when already logged in', async () => {
    useAuthStore().setSession(createSession())

    await router.push('/login?redirect=/articles?page=3')

    expect(router.currentRoute.value.fullPath).toBe('/articles?page=3')
  })

  it('shows the not-found page without login', async () => {
    await router.push('/nope')

    expect(router.currentRoute.value.name).toBe('not-found')
  })

  describe('session changes', () => {
    beforeEach(async () => {
      setupSession(router)
      useAuthStore().setSession(createSession())
      await router.push('/articles?page=2')
    })

    const changeInOtherTab = (value: string | null) => {
      if (value === null) {
        localStorage.removeItem(STORAGE_KEYS.AUTH)
      } else {
        localStorage.setItem(STORAGE_KEYS.AUTH, value)
      }
      window.dispatchEvent(new StorageEvent('storage', { key: STORAGE_KEYS.AUTH }))
      return flushPromises()
    }

    it('follows logout and login in another tab', async () => {
      await changeInOtherTab(null)
      expect(router.currentRoute.value.name).toBe('login')

      await changeInOtherTab(JSON.stringify(createSession()))
      expect(router.currentRoute.value.fullPath).toBe('/articles?page=2')
    })

    it('adopts a newer session from another tab instead of clearing it', async () => {
      localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(createSession('new-token')))

      notifySessionInvalid(ErrorCode.TOKEN_EXPIRED)
      await flushPromises()

      expect(useAuthStore().token).toBe('new-token')
      expect(localStorage.getItem(STORAGE_KEYS.AUTH)).toContain('new-token')
      expect(router.currentRoute.value.fullPath).toBe('/articles?page=2')
    })

    it('returns to login when the api reports an invalid session', async () => {
      notifySessionInvalid(ErrorCode.TOKEN_EXPIRED)
      await flushPromises()

      expect(useAuthStore().isLoggedIn).toBe(false)
      expect(router.currentRoute.value.query.redirect).toBe('/articles?page=2')
      expect(document.body.textContent).toContain('登入已逾時，請重新登入')
    })
  })
})
