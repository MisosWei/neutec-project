import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import { createMemoryHistory } from 'vue-router'

import { createAppRouter } from '@/router/main-routes'
import { useAuthStore } from '@/stores/auth'
import AdminLayout from '@/views/AdminLayout.vue'

import { createSession } from '../support/auth'

describe('AdminLayout', () => {
  beforeEach(() => localStorage.clear())

  it('shows the user and logs out', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const auth = useAuthStore()
    auth.setSession(createSession())
    const router = createAppRouter(createMemoryHistory())
    await router.push('/articles')
    const wrapper = mount(AdminLayout, { global: { plugins: [pinia, router] } })
    expect(wrapper.text()).toContain('Admin')

    await wrapper.get('button').trigger('click')
    await flushPromises()

    expect(auth.isLoggedIn).toBe(false)
    expect(router.currentRoute.value.fullPath).toBe('/login')
  })
})
