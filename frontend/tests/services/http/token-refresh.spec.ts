import { delay, http as mock, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createPinia, setActivePinia } from 'pinia'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it } from 'vitest'

import { STORAGE_KEYS } from '@/consts/storage-keys'
import { http } from '@/services/http/http-service'
import { useAuthStore, type AuthSession } from '@/stores/auth'

import { createSession } from '../../support/auth'

const server = setupServer()

const problem = (code: string) => HttpResponse.json({ code, detail: code }, { status: 401 })

const otherUser = (token: string): AuthSession => ({
  accessToken: token,
  user: { ...createSession().user, id: 2 },
})

describe('token refresh', () => {
  let refreshCalls = 0
  let received: { token: string | null; body: unknown }[] = []

  /** 只接受 validToken 的 API */
  const acceptOnly = (validToken: string | null) => {
    server.use(
      mock.put('*/api/v1/test', async ({ request }) => {
        const token = request.headers.get('Authorization')
        received.push({ token, body: await request.json() })
        return token === `Bearer ${validToken}`
          ? HttpResponse.json({ ok: true })
          : problem('TOKEN_EXPIRED')
      }),
    )
  }

  const respondRefresh = (respond: () => Response | Promise<Response>) => {
    server.use(
      mock.post('*/api/v1/auth/refresh', () => {
        refreshCalls++
        return respond()
      }),
    )
  }

  /** 登入狀態已清除，且只提示一次 */
  const expectSessionEnded = () => {
    expect(useAuthStore().isLoggedIn).toBe(false)
    expect(document.querySelectorAll('.el-message')).toHaveLength(1)
    expect(document.body.textContent).toContain('登入已逾時，請重新登入')
  }

  const send = () => http.put('/test', { title: '標題' })
  const sendAndGetCode = () =>
    send().then(
      () => expect.unreachable(),
      (error) => error.code,
    )

  beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
  beforeEach(() => {
    localStorage.clear()
    document.body.innerHTML = ''
    setActivePinia(createPinia())
    refreshCalls = 0
    received = []
    useAuthStore().setSession(createSession('old'))
  })
  afterEach(() => server.resetHandlers())
  afterAll(() => server.close())

  it('refreshes the token and resends the same request', async () => {
    acceptOnly('new')
    respondRefresh(() => HttpResponse.json(createSession('new')))

    expect((await send()).data).toEqual({ ok: true })

    expect(received).toEqual([
      { token: 'Bearer old', body: { title: '標題' } },
      { token: 'Bearer new', body: { title: '標題' } },
    ])
    expect(localStorage.getItem(STORAGE_KEYS.AUTH)).toContain('new')
    expect(useAuthStore().isLoggedIn).toBe(true)
  })

  it('refreshes once for requests that expire together', async () => {
    acceptOnly('new')
    respondRefresh(() => HttpResponse.json(createSession('new')))

    await Promise.all([send(), send(), send()])

    expect(refreshCalls).toBe(1)
  })

  it('resends a request at most once', async () => {
    acceptOnly(null)
    respondRefresh(() => HttpResponse.json(createSession('new')))

    expect(await sendAndGetCode()).toBe('TOKEN_EXPIRED')

    expect(received).toHaveLength(2)
    expect(refreshCalls).toBe(1)
    expectSessionEnded()
  })

  it('ends the session once when the refresh token is rejected', async () => {
    acceptOnly('new')
    respondRefresh(() => problem('REFRESH_TOKEN_INVALID'))

    expect(await Promise.all([sendAndGetCode(), sendAndGetCode()])).toEqual([
      'REFRESH_TOKEN_INVALID',
      'REFRESH_TOKEN_INVALID',
    ])

    expectSessionEnded()
  })

  it('stays logged in and can retry when the refresh has a network error', async () => {
    acceptOnly('new')
    respondRefresh(() => HttpResponse.error())

    expect(await sendAndGetCode()).toBe('NETWORK_ERROR')
    expect(refreshCalls).toBe(2)
    expect(document.querySelectorAll('.el-message')).toHaveLength(1)
    expect(useAuthStore().token).toBe('old')
    expect(useAuthStore().isLoggedIn).toBe(true)

    respondRefresh(() => HttpResponse.json(createSession('new')))
    expect((await send()).data).toEqual({ ok: true })
  })

  it('retries the refresh once without a message when the response is lost', async () => {
    acceptOnly('new')
    respondRefresh(() =>
      refreshCalls === 1 ? HttpResponse.error() : HttpResponse.json(createSession('new')),
    )

    expect((await send()).data).toEqual({ ok: true })

    expect(refreshCalls).toBe(2)
    expect(document.querySelector('.el-message')).toBeNull()
  })

  it('retries a timed out refresh within the grace period of the api', async () => {
    acceptOnly('new')
    const times: number[] = []
    respondRefresh(async () => {
      times.push(Date.now())
      if (refreshCalls === 1) {
        await delay('infinite')
      }
      return HttpResponse.json(createSession('new'))
    })

    expect((await send()).data).toEqual({ ok: true })

    expect(times[1]! - times[0]!).toBeLessThan(8_000)
  }, 12_000)

  it('does not wait for itself when the refresh api reports an expired token', async () => {
    acceptOnly('new')
    respondRefresh(() => problem('TOKEN_EXPIRED'))

    expect(await sendAndGetCode()).toBe('TOKEN_EXPIRED')

    expect(refreshCalls).toBe(1)
    expectSessionEnded()
  })

  it('refreshes when the token of another tab has expired too', async () => {
    acceptOnly('new')
    respondRefresh(() => HttpResponse.json(createSession('new')))
    localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(createSession('also-old')))

    expect((await send()).data).toEqual({ ok: true })

    expect(received.map(({ token }) => token)).toEqual([
      'Bearer old',
      'Bearer also-old',
      'Bearer new',
    ])
    expect(refreshCalls).toBe(1)
  })

  it('uses the token refreshed by another tab', async () => {
    acceptOnly('new')
    localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(createSession('new')))

    expect((await send()).data).toEqual({ ok: true })

    expect(refreshCalls).toBe(0)
  })

  it('does not resend the request as another user', async () => {
    acceptOnly('other')
    localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(otherUser('other')))

    expect(await sendAndGetCode()).toBe('TOKEN_EXPIRED')

    expect(received).toHaveLength(1)
    expect(useAuthStore().isLoggedIn).toBe(true)
  })

  it('stays logged out when the user logs out during the refresh', async () => {
    acceptOnly('new')
    respondRefresh(() => {
      useAuthStore().clearSession()
      return HttpResponse.json(createSession('new'))
    })

    expect(await sendAndGetCode()).toBe('TOKEN_EXPIRED')

    expect(useAuthStore().isLoggedIn).toBe(false)
    expect(received).toHaveLength(1)
  })

  it('is logged out when the stored session is gone', async () => {
    acceptOnly('new')
    localStorage.clear()

    expect(await sendAndGetCode()).toBe('TOKEN_EXPIRED')

    expect(refreshCalls).toBe(0)
    expect(useAuthStore().isLoggedIn).toBe(false)
  })
})
