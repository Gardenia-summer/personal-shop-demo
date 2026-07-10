import { http } from './http'
import type { ApiResponse } from './types'

export interface AdminHealth {
  status: string
  userId: number
  username: string
  role: 'ADMIN'
}

export const getAdminHealth = () =>
  http.get<ApiResponse<AdminHealth>>('/admin/health')
