import axios from 'axios'

import { requestAuthInterceptor } from '@/services/http/interceptors/request-auth-interceptor'
import { responseErrorInterceptor } from '@/services/http/interceptors/response-error-interceptor'

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15_000,
})

http.interceptors.request.use(requestAuthInterceptor)
http.interceptors.response.use(undefined, responseErrorInterceptor)
