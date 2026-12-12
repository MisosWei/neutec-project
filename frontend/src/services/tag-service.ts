import type { TagItem } from '@/api/types/tag'
import { http } from '@/services/http/http-service'

/** 查詢名稱包含關鍵字的既有標籤 */
export const searchTags = async (keyword: string, limit = 10): Promise<TagItem[]> => {
  const { data } = await http.get<TagItem[]>('/tags', { params: { keyword, limit } })
  return data
}
