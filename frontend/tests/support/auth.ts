import type { AuthSession } from '@/stores/auth'

export const createSession = (accessToken = 'token'): AuthSession => {
  return { accessToken, user: { id: 1, email: 'admin@example.com', displayName: 'Admin' } }
}
