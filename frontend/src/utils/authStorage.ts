import type { UserInfo } from '@/api/auth'

const TOKEN_KEY = 'personal-shop-token'
const USER_KEY = 'personal-shop-user'

export const getStoredToken = () => localStorage.getItem(TOKEN_KEY) ?? ''

export const getStoredUser = (): UserInfo | null => {
  const rawUser = localStorage.getItem(USER_KEY)
  if (!rawUser) {
    return null
  }

  try {
    return JSON.parse(rawUser) as UserInfo
  } catch {
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export const storeAuth = (token: string, user: UserInfo) => {
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export const storeUser = (user: UserInfo) => {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export const clearStoredAuth = () => {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}
