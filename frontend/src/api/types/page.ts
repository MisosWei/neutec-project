/** 分頁查詢的參數 */
export interface PageParams {
  /** 頁碼，從 1 開始 */
  page: number
  size: number
}

/** 分頁查詢的結果 */
export interface PageResult<T> {
  items: T[]
  totalElements: number
  totalPages: number
}
