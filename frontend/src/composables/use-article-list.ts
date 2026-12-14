import type { LocationQuery } from 'vue-router'

import type { ArticleFilters, ArticleListItem, ArticleSearchParams } from '@/api/types/article'
import type { PageParams } from '@/api/types/page'
import { usePagedList } from '@/composables/use-paged-list'
import { ArticleStatus } from '@/enums/article-status'
import { RouteName } from '@/enums/route-name'
import { searchArticles } from '@/services/article-service'
import { getTimeZone } from '@/utils/datetime'
import { parseDate, parseOption, parseText } from '@/utils/route-query'

/** 沒有篩選的條件 */
export const EMPTY_FILTERS: Readonly<ArticleFilters> = { keyword: '', status: '', from: '', to: '' }

/** 由網址取得篩選條件，不正確的值視為不篩選 */
const parseFilters = (query: LocationQuery): ArticleFilters => ({
  keyword: parseText(query.keyword),
  status: parseOption(query.status, Object.values(ArticleStatus)),
  from: parseDate(query.from),
  to: parseDate(query.to),
})

/** 查詢條件對應的 API 參數，日期附上使用者的時區 */
const toParams = (
  { keyword, status, from, to }: ArticleFilters,
  { page, size }: PageParams,
): ArticleSearchParams => ({
  keyword: keyword || undefined,
  status: status || undefined,
  createdFrom: from || undefined,
  createdTo: to || undefined,
  timeZone: from || to ? getTimeZone() : undefined,
  page,
  size,
})

/** 文章列表的查詢狀態 */
export const useArticleList = () =>
  usePagedList<ArticleFilters, ArticleListItem>({
    routeName: RouteName.ARTICLE_LIST,
    parseFilters,
    fetchPage: (filters, params) => searchArticles(toParams(filters, params)),
  })
