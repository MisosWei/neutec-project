import { isAxiosError, isCancel, type AxiosError } from 'axios'

import type { ProblemDetail } from '@/api/types/error'
import { ErrorCode } from '@/enums/error-code'
import { ApiError } from '@/services/http/api-error'
import { notifySessionInvalid } from '@/services/http/session-invalid'
import { useAuthStore } from '@/stores/auth'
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
    case ErrorCode.UNAUTHENTICATED:
      if (isCurrentSession(error)) {
        notifySessionInvalid(apiError.code)
      }
      break
    default:
      logger.error('API error', apiError.code, apiError.traceId)
      ElMessage.error(
        apiError.traceId ? `${apiError.message}（追蹤碼：${apiError.traceId}）` : apiError.message,
      )
  }
  return Promise.reject(apiError)
}

const toApiError = (error: AxiosError): ApiError => {
  if (!error.response) {
    return new ApiError({ code: ErrorCode.NETWORK_ERROR, message: NETWORK_MESSAGE })
  }
  const problem = error.response.data
  return isProblemDetail(problem)
    ? new ApiError({ ...problem, message: problem.detail })
    : new ApiError({ code: ErrorCode.INTERNAL_ERROR, message: UNEXPECTED_MESSAGE })
}

const isProblemDetail = (value: unknown): value is ProblemDetail => {
  const problem = value as Partial<ProblemDetail> | null | undefined
  return typeof problem?.code === 'string' && typeof problem.detail === 'string'
}

/** 失敗的請求使用的是否為目前的 Token */
const isCurrentSession = (error: AxiosError): boolean => {
  const { token } = useAuthStore()
  const sent = error.config?.headers.get('Authorization') ?? null
  return sent === (token ? `Bearer ${token}` : null)
}
