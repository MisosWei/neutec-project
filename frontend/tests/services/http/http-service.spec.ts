import { http as mock, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createPinia, setActivePinia } from 'pinia'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it } from 'vitest'

import { STORAGE_KEYS } from '@/consts/storage-keys'
import { ApiError } from '@/services/http/api-error'
import { http } from '@/services/http/http-service'
import { useAuthStore } from '@/stores/auth'
import { useLoadingStore } from '@/stores/loading'

import { createSession } from '../../support/auth'

const server = setupServer()

const respond = (status: number, body: object) => {
  server.use(mock.get('*/api/v1/test', () => HttpResponse.json(body, { status })))
}

const getError = async (): Promise<ApiError> => {
  return http.get('/test').then(
    () => expect.unreachable(),
    (error) => error,
  )
}

describe('http service', () => {
  beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
  beforeEach(() => {
    localStorage.clear()
    document.body.innerHTML = ''
    setActivePinia(createPinia())
  })
  afterEach(() => server.resetHandlers())
  afterAll(() => server.close())

  it('sends the token only when logged in', async () => {
    const headers: (string | null)[] = []
    server.use(
      mock.get('*/api/v1/test', ({ request }) => {
        headers.push(request.headers.get('Authorization'))
        return HttpResponse.json({})
      }),
    )
    const session = createSession()

    await http.get('/test')
    useAuthStore().setSession(session)
    await http.get('/test')

    expect(headers).toEqual([null, `Bearer ${session.accessToken}`])
  })

  it('ends the session without a message when unauthenticated', async () => {
    useAuthStore().setSession(createSession())
    respond(401, { code: 'UNAUTHENTICATED', detail: 'x' })

    expect((await getError()).code).toBe('UNAUTHENTICATED')
    expect(useAuthStore().isLoggedIn).toBe(false)
    expect(localStorage.getItem(STORAGE_KEYS.AUTH)).toBeNull()
    expect(document.querySelector('.el-message')).toBeNull()
  })

  it('ignores a 401 of a previous token', async () => {
    const auth = useAuthStore()
    auth.setSession(createSession())
    server.use(
      mock.get('*/api/v1/test', () => {
        auth.setSession(createSession('new-token'))
        return HttpResponse.json({ code: 'UNAUTHENTICATED', detail: 'x' }, { status: 401 })
      }),
    )

    await getError()

    expect(auth.token).toBe('new-token')
  })

  it('adopts a newer session of another tab instead of ending it', async () => {
    useAuthStore().setSession(createSession())
    localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(createSession('new-token')))
    respond(401, { code: 'UNAUTHENTICATED', detail: 'x' })

    await getError()

    expect(useAuthStore().token).toBe('new-token')
  })

  it('counts requests as loading until they finish, except skipped ones', async () => {
    const loading = useLoadingStore()
    const counts: number[] = []
    server.use(
      mock.get('*/api/v1/test', () => {
        counts.push(loading.pending)
        return HttpResponse.json({})
      }),
    )

    await http.get('/test')
    await http.get('/test', { skipLoading: true })
    server.use(mock.get('*/api/v1/test', () => HttpResponse.error()))
    await getError()

    expect(counts).toEqual([1, 0])
    expect(loading.pending).toBe(0)
  })

  it('passes field errors to the caller without a message', async () => {
    const errors = [{ field: 'email', message: 'Email 格式不正確' }]
    respond(400, { code: 'VALIDATION_FAILED', detail: '輸入資料驗證失敗', errors })

    expect((await getError()).errors).toEqual(errors)
    expect(document.querySelector('.el-message')).toBeNull()
  })

  it('shows the trace id of an internal error', async () => {
    respond(500, { code: 'INTERNAL_ERROR', detail: '系統發生錯誤', traceId: 'abc123' })

    await getError()

    expect(document.body.textContent).toContain('系統發生錯誤（追蹤碼：abc123）')
  })

  it('handles responses that are not ProblemDetail', async () => {
    server.use(mock.get('*/api/v1/test', () => HttpResponse.html('<h1>502</h1>', { status: 502 })))

    const error = await getError()

    expect(error).toBeInstanceOf(ApiError)
    expect(error.code).toBe('INTERNAL_ERROR')
    expect(document.body.textContent).toContain('系統發生錯誤，請稍後再試')
  })

  it('handles network errors', async () => {
    server.use(mock.get('*/api/v1/test', () => HttpResponse.error()))

    expect((await getError()).code).toBe('NETWORK_ERROR')
    expect(document.body.textContent).toContain('無法連線至伺服器')
  })
})
