import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { delay, http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { createPinia, setActivePinia } from 'pinia'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, type Router } from 'vue-router'

import { UserRole } from '@/enums/user-role'
import { createAppRouter } from '@/router/main-routes'
import { useAuthStore } from '@/stores/auth'
import ArticleListView from '@/views/article/ArticleListView.vue'

import { createListItem, createPage } from '../../support/article'
import { createSession } from '../../support/auth'

const URL_PATTERN = '*/api/v1/articles'
const server = setupServer()

describe('ArticleListView', () => {
  let router: Router
  let wrapper: VueWrapper
  let queries: string[]

  beforeAll(() => server.listen({ onUnhandledFrame: 'error' }))
  beforeEach(() => {
    localStorage.clear()
    document.body.innerHTML = ''
    queries = []
  })
  afterEach(() => {
    wrapper.unmount()
    server.resetHandlers()
  })
  afterAll(() => server.close())

  const respond = (resolve: (query: URLSearchParams) => object) =>
    server.use(
      http.get(URL_PATTERN, ({ request }) => {
        const { search, searchParams } = new URL(request.url)
        queries.push(search)
        return HttpResponse.json(resolve(searchParams))
      }),
    )

  const open = async (path = '/articles', session = createSession()) => {
    const pinia = createPinia()
    setActivePinia(pinia)
    useAuthStore().setSession(session)
    router = createAppRouter(createMemoryHistory())
    await router.push(path)
    wrapper = mount(ArticleListView, {
      global: { plugins: [pinia, router] },
      attachTo: document.body,
    })
  }

  const waitForText = (text: string) =>
    vi.waitFor(() => expect(wrapper.text()).toContain(text), { timeout: 3000 })

  const clickButton = async (text: string, root: ParentNode = document.body) => {
    const button = [...root.querySelectorAll('button')].find(
      (element) => element.textContent?.trim() === text,
    )
    button!.click()
    await flushPromises()
  }

  it('shows articles and only allows changing own articles', async () => {
    respond(() => createPage([createListItem(1), createListItem(2, 2)]))

    await open()
    await waitForText('文章 2')

    const rows = wrapper.findAll('.el-table__body tbody tr')
    expect(rows).toHaveLength(2)
    expect(rows[0]!.text()).toContain('已發佈')
    expect(rows[0]!.text()).toContain('編輯')
    expect(rows[1]!.text()).toContain('User')
    expect(rows[1]!.text()).not.toContain('編輯')
    expect(rows[1]!.text()).not.toContain('刪除')
  })

  it('allows an admin to change all articles', async () => {
    respond(() => createPage([createListItem(1), createListItem(2, 2)]))

    await open('/articles', createSession('token', UserRole.ADMIN))
    await waitForText('文章 2')

    for (const row of wrapper.findAll('.el-table__body tbody tr')) {
      expect(row.text()).toContain('編輯')
      expect(row.text()).toContain('刪除')
    }
  })

  it('restores the search from the url', async () => {
    respond(() => createPage([createListItem(1)], 2, 2))

    await open('/articles?keyword=vue&page=2')
    await waitForText('文章 1')

    expect(queries).toEqual(['?keyword=vue&page=2&size=10'])
    expect((wrapper.get('[name="keyword"]').element as HTMLInputElement).value).toBe('vue')
  })

  it('searches from the first page and keeps the keyword in the url', async () => {
    respond(() => createPage([createListItem(1)], 1, 3))
    await open('/articles?page=3')
    await waitForText('文章 1')

    await wrapper.get('[name="keyword"]').setValue(' 咖啡 ')
    await wrapper.get('form.search').trigger('submit')

    await vi.waitFor(() => expect(queries).toHaveLength(2))
    expect(router.currentRoute.value.query).toEqual({ keyword: '咖啡' })
  })

  it('uses the defaults when the url is invalid', async () => {
    respond(() => createPage([createListItem(1)]))

    await open('/articles?page=abc&size=7&status=X&from=2026-02-30')
    await waitForText('文章 1')

    expect(queries).toEqual(['?page=1&size=10'])
  })

  it('filters by status and dates with the time zone, then clears all filters', async () => {
    vi.stubEnv('TZ', 'Asia/Taipei')
    respond(() => createPage([createListItem(1)]))
    await open('/articles?status=DRAFT&from=2026-12-09&to=2026-12-10')
    await waitForText('文章 1')
    vi.unstubAllEnvs()

    expect(Object.fromEntries(new URLSearchParams(queries[0]))).toEqual({
      status: 'DRAFT',
      createdFrom: '2026-12-09',
      createdTo: '2026-12-10',
      timeZone: 'Asia/Taipei',
      page: '1',
      size: '10',
    })

    await wrapper.get('[name="keyword"]').setValue('a')
    await wrapper.get('form.search').trigger('submit')
    await vi.waitFor(() =>
      expect(router.currentRoute.value.query).toEqual({
        keyword: 'a',
        status: 'DRAFT',
        from: '2026-12-09',
        to: '2026-12-10',
      }),
    )

    await clickButton('清除')
    await vi.waitFor(() => expect(router.currentRoute.value.query).toEqual({}))
  })

  it('changes the page size from the first page and keeps it when searching', async () => {
    respond(() => ({ ...createPage([createListItem(1)], 1, 3), totalElements: 60 }))
    await open('/articles?keyword=a&page=3')
    await waitForText('文章 1')

    wrapper.getComponent({ name: 'ElPagination' }).vm.$emit('size-change', 20)
    await vi.waitFor(() => expect(queries.at(-1)).toBe('?keyword=a&page=1&size=20'))
    expect(router.currentRoute.value.query).toEqual({ keyword: 'a', size: '20' })

    await wrapper.get('[name="keyword"]').setValue('b')
    await wrapper.get('form.search').trigger('submit')
    await vi.waitFor(() => expect(queries.at(-1)).toBe('?keyword=b&page=1&size=20'))
  })

  it('moves to the last page when the page has no articles', async () => {
    respond((query) =>
      query.get('page') === '3' ? createPage([], 3, 2) : createPage([createListItem(7)], 2, 2),
    )

    await open('/articles?page=3')
    await waitForText('文章 7')

    expect(router.currentRoute.value.query.page).toBe('2')
  })

  it('ignores the result of an outdated search', async () => {
    server.use(
      http.get(URL_PATTERN, async ({ request }) => {
        const slow = !new URL(request.url).searchParams.has('keyword')
        await delay(slow ? 120 : 10)
        return HttpResponse.json(createPage([createListItem(slow ? 1 : 2)]))
      }),
    )
    await open()

    await router.push('/articles?keyword=new')
    await waitForText('文章 2')
    await delay(200)

    expect(wrapper.text()).not.toContain('文章 1')
  })

  it('shows a message when nothing is found', async () => {
    respond(() => ({ ...createPage([]), totalPages: 0 }))

    await open('/articles?keyword=none')

    await waitForText('找不到符合的文章')
  })

  it('shows a message when loading fails', async () => {
    server.use(http.get(URL_PATTERN, () => HttpResponse.error()))

    await open()

    await waitForText('文章載入失敗')
    expect(wrapper.text()).not.toContain('找不到符合的文章')
    expect(document.body.textContent).toContain('無法連線至伺服器')
  })

  it('deletes after confirmation and reloads', async () => {
    let deleted = false
    respond(() =>
      createPage(deleted ? [createListItem(2)] : [createListItem(1), createListItem(2)]),
    )
    server.use(
      http.delete(`${URL_PATTERN}/1`, () => {
        deleted = true
        return new HttpResponse(null, { status: 204 })
      }),
    )
    await open()
    await waitForText('文章 1')

    await clickButton('刪除')
    await vi.waitFor(() => expect(document.body.textContent).toContain('確定要刪除「文章 1」嗎？'))
    expect(deleted).toBe(false)
    await clickButton('刪除', document.querySelector('.el-message-box')!)

    await vi.waitFor(() => expect(wrapper.text()).not.toContain('文章 1'))
    expect(document.body.textContent).toContain('文章已刪除')
  })
})
