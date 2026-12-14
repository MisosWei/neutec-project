import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createPinia, setActivePinia } from 'pinia'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'

import ArticleFormDialog from '@/components/article/ArticleFormDialog.vue'
import TagInput from '@/components/article/TagInput.vue'
import { formatDateTime } from '@/utils/datetime'

import { createDetail } from '../../support/article'

const URL_PATTERN = '*/api/v1/articles'
const server = setupServer()

describe('ArticleFormDialog', () => {
  let wrapper: VueWrapper

  beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
  beforeEach(() => {
    localStorage.clear()
    document.body.innerHTML = ''
    setActivePinia(createPinia())
  })
  afterEach(() => {
    wrapper.unmount()
    server.resetHandlers()
  })
  afterAll(() => server.close())

  const open = async (articleId: number | null) => {
    wrapper = mount(ArticleFormDialog, {
      props: { articleId },
      attachTo: document.body,
      global: { stubs: { transition: false } },
    })
    await flushPromises()
  }
  const input = (name: string) =>
    document.querySelector<HTMLInputElement | HTMLTextAreaElement>(`[name="${name}"]`)!
  const fill = async (name: string, value: string) => {
    input(name).value = value
    input(name).dispatchEvent(new Event('input'))
    await flushPromises()
  }
  const click = async (text: string) => {
    const button = [...document.querySelectorAll('button')].find(
      (element) => element.textContent?.trim() === text,
    )
    button!.click()
    await flushPromises()
  }
  const waitForText = (text: string) =>
    vi.waitFor(() => expect(document.body.textContent).toContain(text))

  const serveArticle = (...versions: ReturnType<typeof createDetail>[]) => {
    let index = 0
    server.use(
      http.get(`${URL_PATTERN}/5`, () =>
        HttpResponse.json(versions[Math.min(index++, versions.length - 1)]!),
      ),
    )
  }

  it('validates required fields', async () => {
    await open(null)
    expect(document.body.textContent).not.toContain('建立時間')

    await click('儲存')

    await waitForText('請輸入標題')
    await waitForText('請輸入內容')
    expect(wrapper.emitted('saved')).toBeUndefined()
  })

  it('rejects blank and over-length values', async () => {
    await open(null)
    await fill('title', 'x'.repeat(101))
    await fill('content', ' \n ')

    await click('儲存')

    await waitForText('標題不可超過 100 字')
    await waitForText('請輸入內容')
  })

  it('creates an article', async () => {
    let body: unknown
    server.use(
      http.post(URL_PATTERN, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json(createDetail(), { status: 201 })
      }),
    )
    await open(null)
    await fill('title', ' 標題 ')
    await fill('content', ' 內容 ')
    wrapper.getComponent(TagInput).vm.$emit('update:modelValue', ['a'])

    await click('儲存')

    await vi.waitFor(() => expect(wrapper.emitted('saved')).toHaveLength(1))
    expect(body).toEqual({ title: '標題', content: ' 內容 ', tags: ['a'], status: 'DRAFT' })
  })

  it('fills the form and sends the version when editing', async () => {
    let body: unknown
    serveArticle(createDetail())
    server.use(
      http.put(`${URL_PATTERN}/5`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json(createDetail())
      }),
    )
    await open(5)
    await vi.waitFor(() => expect(input('title').value).toBe('文章 5'))

    const info = document.querySelector('.info')!.textContent
    expect(info).toContain('作者Admin')
    expect(document.querySelector('.el-form')!.lastElementChild!.classList).toContain('info')
    expect(info).toContain(formatDateTime('2026-12-10T05:30:00Z'))

    await fill('title', '新標題')
    await click('儲存')

    await vi.waitFor(() => expect(wrapper.emitted('saved')).toHaveLength(1))
    expect(body).toEqual({
      title: '新標題',
      content: '第一行\n第二行',
      tags: ['vue'],
      status: 'PUBLISHED',
      version: 3,
    })
  })

  it('keeps the input or loads the latest content on version conflict', async () => {
    serveArticle(createDetail(), createDetail({ title: '別人改的', version: 4 }))
    server.use(
      http.put(`${URL_PATTERN}/5`, () =>
        HttpResponse.json({ code: 'ARTICLE_VERSION_CONFLICT', detail: 'x' }, { status: 409 }),
      ),
    )
    await open(5)
    await vi.waitFor(() => expect(input('title').value).toBe('文章 5'))
    await fill('title', '我改的')

    await click('儲存')
    await waitForText('文章已被其他人修改')
    await click('返回')
    expect(input('title').value).toBe('我改的')

    await vi.waitFor(() => expect(document.querySelector('.el-message-box')).toBeNull())
    await click('儲存')
    await waitForText('文章已被其他人修改')
    await click('載入最新內容')
    await vi.waitFor(() => expect(input('title').value).toBe('別人改的'))
    expect(wrapper.emitted('saved')).toBeUndefined()
  })

  it('shows field errors returned by the server', async () => {
    server.use(
      http.post(URL_PATTERN, () =>
        HttpResponse.json(
          {
            code: 'VALIDATION_FAILED',
            detail: 'x',
            errors: [
              { field: 'title', message: '標題錯誤' },
              { field: 'tags[0]', message: '標籤錯誤' },
            ],
          },
          { status: 400 },
        ),
      ),
    )
    await open(null)
    await fill('title', 't')
    await fill('content', 'c')

    await click('儲存')

    await waitForText('標題錯誤')
    await waitForText('標籤錯誤')
  })

  it('reports a missing article once', async () => {
    server.use(
      http.get(`${URL_PATTERN}/5`, () =>
        HttpResponse.json({ code: 'ARTICLE_NOT_FOUND', detail: '文章不存在' }, { status: 404 }),
      ),
    )

    await open(5)

    await vi.waitFor(() => expect(wrapper.emitted('unavailable')).toHaveLength(1))
    await waitForText('文章不存在')
  })

  it('asks before discarding changes', async () => {
    await open(null)
    await fill('title', 'x')

    await click('取消')
    await waitForText('尚未儲存，確定放棄修改嗎？')
    await click('繼續編輯')
    expect(wrapper.emitted('closed')).toBeUndefined()

    await vi.waitFor(() => expect(document.querySelector('.el-message-box')).toBeNull())
    await click('取消')
    await waitForText('尚未儲存')
    await click('放棄修改')
    await vi.waitFor(() => expect(wrapper.emitted('closed')).toHaveLength(1))
  })

  it('closes directly when nothing has changed', async () => {
    await open(null)

    await click('取消')

    await vi.waitFor(() => expect(wrapper.emitted('closed')).toHaveLength(1))
  })
})
