import type { LoginPayload, LoginResult } from '@/api/types/auth'
import { http } from '@/services/http/http-service'

/** 登入 */
export const login = async (payload: LoginPayload): Promise<LoginResult> => {
  const { data } = await http.post<LoginResult>('/auth/login', payload)
  return data
}

/** 登出，使伺服器端的登入失效 */
export const logout = async (): Promise<void> => {
  await http.post('/auth/logout')
}
