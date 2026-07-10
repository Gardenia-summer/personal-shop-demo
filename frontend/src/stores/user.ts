import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import {
  getCurrentUser,
  login as loginApi,
  register as registerApi,
  type LoginRequest,
  type RegisterRequest,
  type UserInfo
} from '@/api/auth'
import {
  clearStoredAuth,
  getStoredToken,
  getStoredUser,
  storeAuth,
  storeUser
} from '@/utils/authStorage'

export const useUserStore = defineStore('user', () => {
  const token = ref(getStoredToken())
  const user = ref<UserInfo | null>(getStoredUser())
  const initialized = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value))
  const isAdmin = computed(() => user.value?.role === 'ADMIN')

  const login = async (payload: LoginRequest) => {
    const response = await loginApi(payload)
    const result = response.data.data

    token.value = result.token
    user.value = result.user
    initialized.value = true
    storeAuth(result.token, result.user)
  }

  const register = async (payload: RegisterRequest) => {
    const response = await registerApi(payload)
    return response.data.data
  }

  const fetchCurrentUser = async () => {
    const response = await getCurrentUser()
    user.value = response.data.data
    storeUser(response.data.data)
    return response.data.data
  }

  const clearAuth = () => {
    token.value = ''
    user.value = null
    initialized.value = true
    clearStoredAuth()
  }

  const initialize = async () => {
    if (initialized.value) {
      return
    }

    if (!token.value) {
      user.value = null
      initialized.value = true
      clearStoredAuth()
      return
    }

    try {
      await fetchCurrentUser()
    } catch {
      clearAuth()
    } finally {
      initialized.value = true
    }
  }

  return {
    token,
    user,
    initialized,
    isLoggedIn,
    isAdmin,
    login,
    register,
    fetchCurrentUser,
    initialize,
    clearAuth
  }
})
