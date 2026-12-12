import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { delay, http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createPinia, setActivePinia } from 'pinia'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, type Router } from 'vue-router'

import { createAppRouter } from '@/router/main-routes'
import { useAuthStore } from '@/stores/auth'
import LoginView from '@/views/auth/LoginView.vue'

import { createSession } from '../../support/auth'

const LOGIN_URL = '*/api/v1/auth/login'
const server = setupServer()

describe('LoginView', () => {
  let router: Router
  let wrapper: VueWrapper

  beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
  beforeEach(async () => {
    localStorage.clear()
    const pinia = createPinia()
    setActivePinia(pinia)
    router = createAppRouter(createMemoryHistory())
    await router.push('/login?redirect=/articles?page=2')
    wrapper = mount(LoginView, { global: { plugins: [pinia, router] }, attachTo: document.body })
  })
  afterEach(() => {
    wrapper.unmount()
    server.resetHandlers()
  })
  afterAll(() => server.close())

  const email = () => wrapper.get('input[name="email"]')
  const password = () => wrapper.get('input[name="password"]')

  const submit = async (emailValue: string, passwordValue: string) => {
    await email().setValue(emailValue)
    await password().setValue(passwordValue)
    await wrapper.get('form').trigger('submit')
  }

  it('links labels to inputs', () => {
    const labels = wrapper.findAll('label').map((label) => [label.text(), label.attributes('for')])

    expect(labels).toEqual([
      ['Email', email().attributes('id')],
      ['密碼', password().attributes('id')],
    ])
  })

  it('validates on blur, then while typing', async () => {
    await email().setValue('admin@')
    await flushPromises()
    expect(wrapper.text()).not.toContain('Email 格式不正確')

    await email().trigger('blur')
    await vi.waitFor(() => expect(wrapper.text()).toContain('Email 格式不正確'))

    await email().setValue('admin@example.com')
    await vi.waitFor(() => expect(wrapper.find('.is-error').exists()).toBe(false))
  })

  it('disables native validation', () => {
    expect(wrapper.get('form').attributes()).toHaveProperty('novalidate')
  })

  it('requires both fields on submit', async () => {
    await wrapper.get('form').trigger('submit')

    await vi.waitFor(() => {
      expect(wrapper.text()).toContain('請輸入 Email')
      expect(wrapper.text()).toContain('請輸入密碼')
    })
  })

  it('trims the email, logs in and opens the original page', async () => {
    const session = createSession()
    let body: unknown
    server.use(
      http.post(LOGIN_URL, async ({ request }) => {
        body = await request.json()
        await delay(20)
        return HttpResponse.json({ ...session, tokenType: 'Bearer', expiresIn: 1800 })
      }),
    )

    await submit('\u3000admin@example.com\u00a0', 'admin')
    await vi.waitFor(() => expect(wrapper.find('button.is-loading').exists()).toBe(true))

    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/articles?page=2'))
    expect(body).toEqual({ email: 'admin@example.com', password: 'admin' })
    expect(useAuthStore().user).toEqual(session.user)
  })

  it('shows an error until the next submit when credentials are wrong', async () => {
    server.use(
      http.post(LOGIN_URL, () =>
        HttpResponse.json(
          { code: 'INVALID_CREDENTIALS', detail: '帳號或密碼錯誤' },
          { status: 401 },
        ),
      ),
    )

    await submit('admin@example.com', 'wrong')

    await vi.waitFor(() =>
      expect(wrapper.get('[role="alert"].el-alert').text()).toBe('帳號或密碼錯誤'),
    )
    expect(router.currentRoute.value.name).toBe('login')
    expect(useAuthStore().isLoggedIn).toBe(false)
  })

  it('shows field errors returned by the server', async () => {
    server.use(
      http.post(LOGIN_URL, () =>
        HttpResponse.json(
          {
            code: 'VALIDATION_FAILED',
            detail: '輸入資料驗證失敗',
            errors: [{ field: 'email', message: '伺服器訊息' }],
          },
          { status: 400 },
        ),
      ),
    )

    await submit('admin@example.com', 'admin')

    await vi.waitFor(() => expect(wrapper.text()).toContain('伺服器訊息'))
  })
})
