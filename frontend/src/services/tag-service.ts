import type { TagItem } from '@/api/types/tag'
import { http } from '@/services/http/http-service'

/** 查詢名稱包含關鍵字的既有標籤；輸入時頻繁呼叫，不顯示全域 loading */
export const searchTags = async (keyword: string, limit = 10): Promise<TagItem[]> => {
  const { data } = await http.get<TagItem[]>('/tags', {
    params: { keyword, limit },
    skipLoading: true,
  })
  return data
}
