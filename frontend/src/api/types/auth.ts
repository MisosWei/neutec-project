import type { components } from '@/api/schema'

type Schemas = components['schemas']

export type LoginPayload = Schemas['LoginRequestDto']

export type AuthUser = Required<Schemas['LoginUserDto']>

export type LoginResult = Required<Omit<Schemas['LoginResponseDto'], 'user'>> & { user: AuthUser }
