import axios from 'axios'

import { requestAuthInterceptor } from '@/services/http/interceptors/request-auth-interceptor'
import { responseErrorInterceptor } from '@/services/http/interceptors/response-error-interceptor'
import { createTokenRefreshInterceptor } from '@/services/http/interceptors/token-refresh-interceptor'

/** 呼叫後端 API 的 Axios 實例 */
export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15_000,
})

http.interceptors.request.use(requestAuthInterceptor)
http.interceptors.response.use(undefined, createTokenRefreshInterceptor(http))
http.interceptors.response.use(undefined, responseErrorInterceptor)
