import axios, { AxiosError } from 'axios'

import type { ApiResponse } from './types'
import { getStoredToken } from '@/utils/authStorage'

export const http = axios.create({
  baseURL: '/api',
  timeout: 10000
})

http.interceptors.request.use((config) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let handlingUnauthorized = false
let unauthorizedHandler: ((message: string) => void | Promise<void>) | null = null

export const setUnauthorizedHandler = (
  handler: (message: string) => void | Promise<void>
) => {
  unauthorizedHandler = handler
}

http.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<null>>) => {
    if (error.response?.status === 401 && !handlingUnauthorized) {
      handlingUnauthorized = true

      try {
        const message = error.response.data?.message || '登录状态已失效，请重新登录'
        await unauthorizedHandler?.(message)
      } finally {
        handlingUnauthorized = false
      }
    }

    return Promise.reject(error)
  }
)
