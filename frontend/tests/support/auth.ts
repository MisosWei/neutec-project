import { UserRole } from '@/enums/user-role'
import type { AuthSession } from '@/stores/auth'

export const createSession = (accessToken = 'token', role = UserRole.USER): AuthSession => {
  return { accessToken, user: { id: 1, email: 'admin@example.com', displayName: 'Admin', role } }
}
