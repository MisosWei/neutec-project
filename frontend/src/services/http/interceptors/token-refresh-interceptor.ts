import {
  isAxiosError,
  type AxiosInstance,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'

import type { LoginResult } from '@/api/types/auth'
import type { ProblemDetail } from '@/api/types/error'
import { ErrorCode } from '@/enums/error-code'
import { useAuthStore } from '@/stores/auth'
import { hasBearerToken } from '@/utils/http-header'

const REFRESH_PATH = '/auth/refresh'
// 加上一次重試後，須在後端的寬限時間（app.refresh-token.reuse-grace）內送達
const REFRESH_TIMEOUT = 5_000

/** Access Token 過期時換發並重送請求，每個請求最多換發一次；其他錯誤交由下一個攔截器處理 */
export const createTokenRefreshInterceptor = (http: AxiosInstance) => {
  let refreshing: Promise<void> | null = null

  /** 換發 Token；換發期間已登出或改為其他登入時，不採用換發結果 */
  const refresh = async () => {
    const auth = useAuthStore()
    const expiredToken = auth.token
    const { data } = await http.post<LoginResult>(REFRESH_PATH, undefined, {
      timeout: REFRESH_TIMEOUT,
    })
    auth.syncFromStorage()
    if (auth.token === expiredToken) {
      auth.setSession({ accessToken: data.accessToken, user: data.user })
    }
  }

  /** 同時過期的請求共用同一次換發 */
  const refreshOnce = () => {
    refreshing ??= refresh().finally(() => (refreshing = null))
    return refreshing
  }

  /** 重送請求，retried 為是否已用掉換發或重試的機會 */
  const resend = (config: InternalAxiosRequestConfig, retried: boolean) => {
    const next: InternalAxiosRequestConfig = { ...config, retried }
    return http.request(next)
  }

  return async (error: unknown): Promise<AxiosResponse> => {
    if (!isAxiosError<Partial<ProblemDetail> | undefined>(error) || !error.config) {
      throw error
    }
    const { config } = error
    if (config.url === REFRESH_PATH) {
      // 沒有收到回應時重試一次
      if (!error.response && !config.retried) {
        return resend(config, true)
      }
      throw error
    }
    if (error.response?.data?.code !== ErrorCode.TOKEN_EXPIRED || config.retried) {
      throw error
    }

    const auth = useAuthStore()
    // 採用其他分頁已換發的 Token
    auth.syncFromStorage()
    const needsRefresh = auth.isLoggedIn && hasBearerToken(config.headers, auth.token)
    if (needsRefresh) {
      await refreshOnce()
    }
    if (!auth.user || auth.user.id !== config.userId) {
      throw error
    }
    return resend(config, needsRefresh)
  }
}
