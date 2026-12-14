import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import type { AuthUser } from '@/api/types/auth'
import { STORAGE_KEYS } from '@/consts/storage-keys'
import { UserRole } from '@/enums/user-role'

/** 登入狀態 */
export interface AuthSession {
  accessToken: string
  user: AuthUser
}

/** 資料是否為完整的登入狀態 */
const isAuthSession = (value: unknown): value is AuthSession => {
  const session = value as Partial<AuthSession> | null
  return (
    typeof session?.accessToken === 'string' &&
    typeof session.user?.id === 'number' &&
    typeof session.user.email === 'string' &&
    typeof session.user.displayName === 'string' &&
    Object.values(UserRole).includes(session.user.role)
  )
}

/** 讀取 localStorage 的登入狀態；資料不存在或損壞時回傳 null */
const readSession = (): AuthSession | null => {
  try {
    const value: unknown = JSON.parse(localStorage.getItem(STORAGE_KEYS.AUTH) ?? 'null')
    return isAuthSession(value) ? value : null
  } catch {
    return null
  }
}

/** 登入狀態，同步存放於 localStorage */
export const useAuthStore = defineStore('auth', () => {
  const session = ref<AuthSession | null>(readSession())

  const token = computed(() => session.value?.accessToken ?? null)
  const user = computed(() => session.value?.user ?? null)
  const isLoggedIn = computed(() => session.value !== null)
  const isAdmin = computed(() => user.value?.role === UserRole.ADMIN)

  /** 保存登入狀態 */
  const setSession = (value: AuthSession) => {
    localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(value))
    session.value = value
  }

  /** 清除登入狀態 */
  const clearSession = () => {
    localStorage.removeItem(STORAGE_KEYS.AUTH)
    session.value = null
  }

  /** 以 localStorage 的內容更新登入狀態 */
  const syncFromStorage = () => {
    session.value = readSession()
  }

  return { token, user, isLoggedIn, isAdmin, setSession, clearSession, syncFromStorage }
})
