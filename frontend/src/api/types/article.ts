import type { components } from '@/api/schema'
import type { ArticleStatus } from '@/enums/article-status'

type Schemas = components['schemas']

interface WithAuthorAndStatus {
  author: Required<Schemas['AuthorSummaryDto']>
  status: ArticleStatus
}

type Article<T> = Required<Omit<T, keyof WithAuthorAndStatus>> & WithAuthorAndStatus

export type ArticleListItem = Article<Schemas['ArticleListItemDto']>

export type ArticleDetail = Article<Schemas['ArticleDetailDto']>

export type ArticlePage = Required<Omit<Schemas['PageResponseDtoArticleListItemDto'], 'items'>> & {
  items: ArticleListItem[]
}

export interface ArticlePayload {
  title: string
  content: string
  tags: string[]
  status: ArticleStatus
}

/** 列表的篩選條件，空字串代表不篩選；日期為使用者當地的 YYYY-MM-DD */
export interface ArticleFilters {
  keyword: string
  status: ArticleStatus | ''
  from: string
  to: string
}

export interface ArticleSearchParams {
  keyword?: string
  status?: ArticleStatus
  /** 建立日期的起始日（含），YYYY-MM-DD */
  createdFrom?: string
  /** 建立日期的結束日（含），YYYY-MM-DD */
  createdTo?: string
  /** 建立日期所屬的時區 */
  timeZone?: string
  page: number
  size: number
}
