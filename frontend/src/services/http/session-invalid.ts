import type { ErrorCode } from '@/enums/error-code'

type SessionInvalidHandler = (code: ErrorCode.TOKEN_EXPIRED | ErrorCode.UNAUTHENTICATED) => void

let handler: SessionInvalidHandler = () => {}

/** 註冊登入狀態失效時的處理 */
export const onSessionInvalid = (callback: SessionInvalidHandler) => {
  handler = callback
}

export const notifySessionInvalid = (...args: Parameters<SessionInvalidHandler>) => {
  handler(...args)
}
