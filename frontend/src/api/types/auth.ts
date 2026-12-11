import type { components } from '@/api/schema'

type Schemas = components['schemas']

export type LoginPayload = Schemas['LoginRequest']

export type AuthUser = Required<Schemas['LoginUser']>

export type LoginResult = Required<Omit<Schemas['LoginResponse'], 'user'>> & { user: AuthUser }
