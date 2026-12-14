import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { http as mock, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory } from 'vue-router'

import { createAppRouter } from '@/router/main-routes'
import { useAuthStore } from '@/stores/auth'
import AdminLayout from '@/views/AdminLayout.vue'

import { createSession } from '../support/auth'

const server = setupServer()

describe('AdminLayout', () => {
  beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
  afterEach(() => server.resetHandlers())
  afterAll(() => server.close())
  beforeEach(() => localStorage.clear())

  it.each([
    ['succeeds', () => new HttpResponse(null, { status: 204 })],
    ['fails', () => HttpResponse.error()],
  ])('shows the user and logs out when the api %s', async (_, respond) => {
    let calls = 0
    server.use(
      mock.post('*/api/v1/auth/logout', () => {
        calls++
        return respond()
      }),
    )
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.setSession(createSession())
    const router = createAppRouter(createMemoryHistory())
    await router.push('/articles')
    const wrapper = mount(AdminLayout, { global: { plugins: [pinia, router] } })
    expect(wrapper.text()).toContain('Admin')

    const menu = wrapper.get('.admin-layout__sidebar .el-menu-item')
    expect(menu.text()).toBe('文章管理')
    expect(menu.classes()).toContain('is-active')

    const logout = wrapper.findAll('button').find((button) => button.text() === '登出')
    await logout!.trigger('click')
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/login'))

    expect(calls).toBe(1)
    expect(auth.isLoggedIn).toBe(false)
  })
})
