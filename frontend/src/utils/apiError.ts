import axios from 'axios'

import type { ApiResponse } from '@/api/types'

export const getApiErrorMessage = (error: unknown, fallback: string) => {
  if (axios.isAxiosError<ApiResponse<unknown>>(error)) {
    return error.response?.data?.message || fallback
  }
  return fallback
}

export const getApiErrorStatus = (error: unknown) => {
  if (axios.isAxiosError(error)) {
    return error.response?.status
  }
  return undefined
}
