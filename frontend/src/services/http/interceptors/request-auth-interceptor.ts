import type { InternalAxiosRequestConfig } from 'axios'

import { useAuthStore } from '@/stores/auth'
import { setBearerToken } from '@/utils/http-header'

/** 已登入時帶上 Authorization header，並記錄發出請求的使用者 */
export const requestAuthInterceptor = (config: InternalAxiosRequestConfig) => {
  const { token, user } = useAuthStore()
  config.userId = user?.id
  setBearerToken(config.headers, token)
  return config
}
