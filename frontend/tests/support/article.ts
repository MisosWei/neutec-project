import type { ArticleDetail, ArticleListItem } from '@/api/types/article'
import { ArticleStatus } from '@/enums/article-status'

export const createListItem = (id: number, authorId = 1): ArticleListItem => ({
  id,
  title: `文章 ${id}`,
  status: ArticleStatus.PUBLISHED,
  author: { id: authorId, displayName: authorId === 1 ? 'Admin' : 'User' },
  createDatetime: '2026-12-10T05:30:00Z',
})

export const createPage = (items: ArticleListItem[], page = 1, totalPages = 1) => ({
  items,
  page,
  size: 10,
  totalElements: items.length,
  totalPages,
})

export const createDetail = (overrides: Partial<ArticleDetail> = {}): ArticleDetail => ({
  ...createListItem(5),
  content: '第一行\n第二行',
  tags: ['vue'],
  version: 3,
  updateDatetime: '2026-12-10T05:30:00Z',
  ...overrides,
})
