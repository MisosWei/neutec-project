import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import type { AuthUser } from '@/api/types/auth'
import { STORAGE_KEYS } from '@/consts/storage-keys'

export interface AuthSession {
  accessToken: string
  user: AuthUser
}

const isAuthSession = (value: unknown): value is AuthSession => {
  const session = value as Partial<AuthSession> | null
  return (
    typeof session?.accessToken === 'string' &&
    typeof session.user?.id === 'number' &&
    typeof session.user.email === 'string' &&
    typeof session.user.displayName === 'string'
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

  const setSession = (value: AuthSession) => {
    session.value = value
    localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(value))
  }

  const clearSession = () => {
    session.value = null
    localStorage.removeItem(STORAGE_KEYS.AUTH)
  }

  /** 以 localStorage 的內容更新登入狀態 */
  const syncFromStorage = () => {
    session.value = readSession()
  }

  return { token, user, isLoggedIn, setSession, clearSession, syncFromStorage }
})
