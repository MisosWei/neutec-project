import { computed, ref, watch } from 'vue'
import { useRoute, useRouter, type LocationQueryValue } from 'vue-router'

import type { ArticleFilters, ArticleListItem, ArticleSearchParams } from '@/api/types/article'
import { ArticleStatus } from '@/enums/article-status'
import { RouteName } from '@/enums/route-name'
import { searchArticles } from '@/services/article-service'
import { ApiError } from '@/services/http/api-error'
import { getTimeZone, isDate } from '@/utils/datetime'

const MAX_PAGE = 1_000_000

/** 每頁筆數的選項，第一個為預設值 */
export const PAGE_SIZES = [10, 20, 50]

export const EMPTY_FILTERS: Readonly<ArticleFilters> = { keyword: '', status: '', from: '', to: '' }

interface ListQuery extends ArticleFilters {
  page: number
  size: number
}

type QueryValue = LocationQueryValue | LocationQueryValue[] | undefined

const parseText = (value: QueryValue): string => (typeof value === 'string' ? value.trim() : '')

const parseStatus = (value: QueryValue): ArticleFilters['status'] =>
  Object.values(ArticleStatus).find((status) => status === value) ?? ''

const parseDate = (value: QueryValue): string => {
  const date = parseText(value)
  return isDate(date) ? date : ''
}

const parsePage = (value: QueryValue): number => {
  const page = Number(value)
  return Number.isInteger(page) && page >= 1 && page <= MAX_PAGE ? page : 1
}

const parseSize = (value: QueryValue): number =>
  PAGE_SIZES.find((size) => size === Number(value)) ?? PAGE_SIZES[0]!

/** 查詢條件對應的網址，省略預設值 */
const toLocation = ({ page, size, ...filters }: ListQuery) => ({
  name: RouteName.ARTICLE_LIST,
  query: {
    ...Object.fromEntries(Object.entries(filters).filter(([, value]) => value !== '')),
    ...(page > 1 && { page: String(page) }),
    ...(size !== PAGE_SIZES[0] && { size: String(size) }),
  },
})

/** 查詢條件對應的 API 參數，日期附上使用者的時區 */
const toParams = ({ keyword, status, from, to, page, size }: ListQuery): ArticleSearchParams => ({
  keyword: keyword || undefined,
  status: status || undefined,
  createdFrom: from || undefined,
  createdTo: to || undefined,
  timeZone: from || to ? getTimeZone() : undefined,
  page,
  size,
})

const isSameQuery = (a: ListQuery, b: ListQuery) => JSON.stringify(a) === JSON.stringify(b)

/** 文章列表的查詢狀態，篩選條件、頁碼與每頁筆數同步於網址 */
export const useArticleList = () => {
  const route = useRoute()
  const router = useRouter()

  const query = computed<ListQuery>(() => ({
    keyword: parseText(route.query.keyword),
    status: parseStatus(route.query.status),
    from: parseDate(route.query.from),
    to: parseDate(route.query.to),
    page: parsePage(route.query.page),
    size: parseSize(route.query.size),
  }))
  const filters = computed<ArticleFilters>(() => {
    const { keyword, status, from, to } = query.value
    return { keyword, status, from, to }
  })
  const page = computed(() => query.value.page)
  const size = computed(() => query.value.size)

  const articles = ref<ArticleListItem[]>([])
  const total = ref(0)
  const loading = ref(false)
  const failed = ref(false)

  let latestRequest = 0

  /** 查詢目前網址對應的文章，只採用最後一次查詢的結果 */
  const reload = async () => {
    const request = ++latestRequest
    loading.value = true
    failed.value = false
    try {
      const result = await searchArticles(toParams(query.value))
      if (request !== latestRequest) {
        return
      }
      const lastPage = Math.max(result.totalPages, 1)
      if (page.value > lastPage) {
        await router.replace(toLocation({ ...query.value, page: lastPage }))
        return
      }
      articles.value = result.items
      total.value = result.totalElements
    } catch (error) {
      if (!(error instanceof ApiError)) {
        throw error
      }
      if (request === latestRequest) {
        articles.value = []
        total.value = 0
        failed.value = true
      }
    } finally {
      if (request === latestRequest) {
        loading.value = false
      }
    }
  }

  /** 變更查詢條件；與目前相同時重新查詢 */
  const goTo = async (changes: Partial<ListQuery>) => {
    const next = { ...query.value, ...changes }
    if (isSameQuery(next, query.value)) {
      await reload()
    } else {
      await router.push(toLocation(next))
    }
  }

  /** 以篩選條件搜尋，從第一頁開始 */
  const search = (newFilters: ArticleFilters) => goTo({ ...newFilters, page: 1 })

  const changePage = (newPage: number) => goTo({ page: newPage })

  /** 變更每頁筆數，從第一頁開始 */
  const changeSize = (newSize: number) => goTo({ page: 1, size: newSize })

  watch(
    query,
    (current, previous) => {
      if (route.name === RouteName.ARTICLE_LIST && (!previous || !isSameQuery(current, previous))) {
        void reload()
      }
    },
    { immediate: true },
  )

  return {
    filters,
    page,
    size,
    articles,
    total,
    loading,
    failed,
    search,
    changePage,
    changeSize,
    reload,
  }
}
