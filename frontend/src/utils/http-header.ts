import type { AxiosHeaders } from 'axios'

const AUTHORIZATION = 'Authorization'

/** Authorization header 的值；沒有 Token 時為 null */
const toBearer = (token: string | null) => (token ? `Bearer ${token}` : null)

/** 設定 Authorization header；沒有 Token 時不帶 */
export const setBearerToken = (headers: AxiosHeaders, token: string | null) => {
  headers.set(AUTHORIZATION, toBearer(token))
}

/** Authorization header 是否為指定的 Token */
export const hasBearerToken = (headers: AxiosHeaders, token: string | null): boolean =>
  (headers.get(AUTHORIZATION) ?? null) === toBearer(token)
