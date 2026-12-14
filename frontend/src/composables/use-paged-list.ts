import { computed, ref, watch, type Ref } from 'vue'
import { useRoute, useRouter, type LocationQuery } from 'vue-router'

import type { PageParams, PageResult } from '@/api/types/page'
import { PAGE_SIZES } from '@/consts/pagination'
import type { RouteName } from '@/enums/route-name'
import { ApiError } from '@/services/http/api-error'
import { parsePage, parseSize } from '@/utils/route-query'

interface PagedListOptions<Filters extends object, Item> {
  /** 列表頁的路由名稱 */
  routeName: RouteName
  /** 由網址取得篩選條件，空字串代表不篩選 */
  parseFilters: (query: LocationQuery) => Filters
  /** 查詢一頁資料 */
  fetchPage: (filters: Filters, params: PageParams) => Promise<PageResult<Item>>
}

/** 分頁列表的查詢狀態，篩選條件、頁碼與每頁筆數同步於網址 */
export const usePagedList = <Filters extends object, Item>({
  routeName,
  parseFilters,
  fetchPage,
}: PagedListOptions<Filters, Item>) => {
  interface ListQuery extends PageParams {
    filters: Filters
  }

  const route = useRoute()
  const router = useRouter()

  const query = computed<ListQuery>(() => ({
    filters: parseFilters(route.query),
    page: parsePage(route.query.page),
    size: parseSize(route.query.size),
  }))
  const filters = computed(() => query.value.filters)
  const page = computed(() => query.value.page)
  const size = computed(() => query.value.size)

  const items = ref([]) as Ref<Item[]>
  const total = ref(0)
  const loading = ref(false)
  const failed = ref(false)

  let latestRequest = 0

  /** 查詢條件對應的網址，省略預設值 */
  const toLocation = (target: ListQuery) => ({
    name: routeName,
    query: {
      ...Object.fromEntries(Object.entries(target.filters).filter(([, value]) => value !== '')),
      ...(target.page > 1 && { page: String(target.page) }),
      ...(target.size !== PAGE_SIZES[0] && { size: String(target.size) }),
    },
  })

  /** 兩組查詢條件是否相同 */
  const isSameQuery = (a: ListQuery, b: ListQuery) => JSON.stringify(a) === JSON.stringify(b)

  /** 查詢目前網址對應的資料，只採用最後一次查詢的結果；頁碼超出範圍時前往最後一頁 */
  const reload = async () => {
    const request = ++latestRequest
    loading.value = true
    failed.value = false
    try {
      const result = await fetchPage(filters.value, { page: page.value, size: size.value })
      if (request !== latestRequest) {
        return
      }
      const lastPage = Math.max(result.totalPages, 1)
      if (page.value > lastPage) {
        await router.replace(toLocation({ ...query.value, page: lastPage }))
        return
      }
      items.value = result.items
      total.value = result.totalElements
    } catch (error) {
      if (!(error instanceof ApiError)) {
        throw error
      }
      if (request === latestRequest) {
        items.value = []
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
  const search = (newFilters: Filters) => goTo({ filters: newFilters, page: 1 })

  /** 變更頁碼 */
  const changePage = (newPage: number) => goTo({ page: newPage })

  /** 變更每頁筆數，從第一頁開始 */
  const changeSize = (newSize: number) => goTo({ page: 1, size: newSize })

  watch(
    query,
    (current, previous) => {
      if (route.name === routeName && (!previous || !isSameQuery(current, previous))) {
        void reload()
      }
    },
    { immediate: true },
  )

  return {
    filters,
    page,
    size,
    items,
    total,
    loading,
    failed,
    search,
    changePage,
    changeSize,
    reload,
  }
}
