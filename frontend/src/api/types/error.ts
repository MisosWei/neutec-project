import type { ErrorCode } from '@/enums/error-code'

export interface FieldError {
  field: string
  message: string
}

/** 錯誤回應，格式見 API.md「錯誤格式」 */
export interface ProblemDetail {
  status: number
  detail: string
  code: ErrorCode
  errors?: FieldError[]
  traceId?: string
}
