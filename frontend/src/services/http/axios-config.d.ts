import 'axios'

declare module 'axios' {
  interface AxiosRequestConfig {
    /** 不顯示全域 loading */
    skipLoading?: boolean
  }

  interface InternalAxiosRequestConfig {
    /** 發出請求時的使用者 ID，未登入時為 undefined */
    userId?: number
    /** 是否已用掉換發或重試的機會 */
    retried?: boolean
  }
}
