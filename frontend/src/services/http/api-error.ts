import type { FieldError } from '@/api/types/error'
import type { ErrorCode } from '@/enums/error-code'

interface ApiErrorOptions {
  code: ErrorCode
  message: string
  errors?: FieldError[]
  traceId?: string
}

/** API 呼叫失敗 */
export class ApiError extends Error {
  readonly code: ErrorCode
  readonly errors: FieldError[]
  readonly traceId?: string

  constructor({ code, message, errors = [], traceId }: ApiErrorOptions) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.errors = errors
    this.traceId = traceId
  }
}
