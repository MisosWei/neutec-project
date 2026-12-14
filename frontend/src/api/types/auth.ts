import type { components } from '@/api/schema'
import type { UserRole } from '@/enums/user-role'

type Schemas = components['schemas']

export type LoginPayload = Schemas['LoginRequestDto']

export type AuthUser = Required<Omit<Schemas['LoginUserDto'], 'role'>> & { role: UserRole }

export type LoginResult = Required<Omit<Schemas['LoginResponseDto'], 'user'>> & { user: AuthUser }
