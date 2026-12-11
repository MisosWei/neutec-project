import type { LoginPayload, LoginResult } from '@/api/types/auth'
import { http } from '@/services/http/http-service'

export const login = async (payload: LoginPayload): Promise<LoginResult> => {
  const { data } = await http.post<LoginResult>('/auth/login', payload)
  return data
}
