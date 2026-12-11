import type { InternalAxiosRequestConfig } from 'axios'

import { useAuthStore } from '@/stores/auth'

/** 已登入時帶上 Authorization header */
export const requestAuthInterceptor = (config: InternalAxiosRequestConfig) => {
  const { token } = useAuthStore()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
}
