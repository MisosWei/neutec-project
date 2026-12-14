import { flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, type Router } from 'vue-router'

import { STORAGE_KEYS } from '@/consts/storage-keys'
import { createAppRouter, followSession } from '@/router/main-routes'
import * as menuService from '@/services/menu-service'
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

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('opens the first page of the menu and loads the menu once per user', async () => {
    const getMenus = vi
      .spyOn(menuService, 'getMenus')
      .mockResolvedValue([{ path: '/articles?page=9', title: 'X', icon: 'x' }])
    const auth = useAuthStore()
    auth.setSession(createSession())

    await router.push('/')
    await router.push('/articles')
    expect(getMenus).toHaveBeenCalledTimes(1)

    auth.setSession({ accessToken: 't', user: { ...createSession().user, id: 2 } })
    await router.push('/')
    expect(getMenus).toHaveBeenCalledTimes(2)
    expect(router.currentRoute.value.fullPath).toBe('/articles?page=9')
  })

  it('stays on the home page when the menu is empty', async () => {
    vi.spyOn(menuService, 'getMenus').mockResolvedValue([])
    useAuthStore().setSession(createSession())

    await router.push('/')

    expect(router.currentRoute.value.name).toBe('home')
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
      followSession(router)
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

    it('returns to login and remembers the path when the session ends', async () => {
      useAuthStore().clearSession()
      await flushPromises()

      expect(router.currentRoute.value.name).toBe('login')
      expect(router.currentRoute.value.query.redirect).toBe('/articles?page=2')
    })
  })
})
