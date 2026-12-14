import { isAxiosError, isCancel, type AxiosError } from 'axios'

import type { ProblemDetail } from '@/api/types/error'
import { ErrorCode } from '@/enums/error-code'
import { ApiError } from '@/services/http/api-error'
import { useAuthStore } from '@/stores/auth'
import { hasBearerToken } from '@/utils/http-header'
import { logger } from '@/utils/logger'

const NETWORK_MESSAGE = '無法連線至伺服器，請稍後再試'
const UNEXPECTED_MESSAGE = '系統發生錯誤，請稍後再試'

/** 將錯誤轉為 ApiError，並依錯誤代碼處理（見 API.md「錯誤代碼」） */
export const responseErrorInterceptor = (error: unknown): Promise<never> => {
  if (!isAxiosError(error) || isCancel(error)) {
    return Promise.reject(error)
  }
  const apiError = toApiError(error)

  switch (apiError.code) {
    // 由發出請求的頁面處理
    case ErrorCode.INVALID_CREDENTIALS:
    case ErrorCode.VALIDATION_FAILED:
    case ErrorCode.ARTICLE_VERSION_CONFLICT:
      break
    case ErrorCode.TOKEN_EXPIRED:
    case ErrorCode.REFRESH_TOKEN_INVALID:
    case ErrorCode.UNAUTHENTICATED:
      endSession(error, apiError.code)
      break
    default:
      logger.error('API error', apiError.code, apiError.traceId)
      ElMessage.error(
        apiError.traceId ? `${apiError.message}（追蹤碼：${apiError.traceId}）` : apiError.message,
      )
  }
  return Promise.reject(apiError)
}

/** 清除登入狀態，由 router 導回登入頁；請求使用的不是目前的 Token，或其他分頁已重新登入時不處理 */
const endSession = (error: AxiosError, code: ErrorCode) => {
  const auth = useAuthStore()
  const invalidToken = auth.token
  if (!error.config || !hasBearerToken(error.config.headers, invalidToken)) {
    return
  }
  auth.syncFromStorage()
  if (auth.isLoggedIn && auth.token !== invalidToken) {
    return
  }
  auth.clearSession()
  if (code !== ErrorCode.UNAUTHENTICATED) {
    ElMessage.warning('登入已逾時，請重新登入')
  }
}

/** 將 Axios 的錯誤轉為 ApiError；沒有回應或不是 ProblemDetail 格式時使用通用訊息 */
const toApiError = (error: AxiosError): ApiError => {
  if (!error.response) {
    return new ApiError({ code: ErrorCode.NETWORK_ERROR, message: NETWORK_MESSAGE })
  }
  const problem = error.response.data
  return isProblemDetail(problem)
    ? new ApiError({ ...problem, message: problem.detail })
    : new ApiError({ code: ErrorCode.INTERNAL_ERROR, message: UNEXPECTED_MESSAGE })
}

/** 回應內容是否為 ProblemDetail 格式 */
const isProblemDetail = (value: unknown): value is ProblemDetail => {
  const problem = value as Partial<ProblemDetail> | null | undefined
  return typeof problem?.code === 'string' && typeof problem.detail === 'string'
}
