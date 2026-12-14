import type {
  ArticleDetail,
  ArticlePage,
  ArticlePayload,
  ArticleSearchParams,
} from '@/api/types/article'
import { http } from '@/services/http/http-service'

const PATH = '/articles'

/** 依標題、狀態與建立日期搜尋文章，分頁回傳 */
export const searchArticles = async (params: ArticleSearchParams): Promise<ArticlePage> => {
  const { data } = await http.get<ArticlePage>(PATH, { params })
  return data
}

/** 取得文章詳細資料 */
export const getArticle = async (id: number): Promise<ArticleDetail> => {
  const { data } = await http.get<ArticleDetail>(`${PATH}/${id}`)
  return data
}

/** 新增文章 */
export const createArticle = async (payload: ArticlePayload): Promise<ArticleDetail> => {
  const { data } = await http.post<ArticleDetail>(PATH, payload)
  return data
}

/** 編輯文章，version 為取得文章時的版本號 */
export const updateArticle = async (
  id: number,
  payload: ArticlePayload & { version: number },
): Promise<ArticleDetail> => {
  const { data } = await http.put<ArticleDetail>(`${PATH}/${id}`, payload)
  return data
}

/** 刪除文章 */
export const deleteArticle = async (id: number): Promise<void> => {
  await http.delete(`${PATH}/${id}`)
}
