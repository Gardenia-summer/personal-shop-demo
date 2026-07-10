import { http } from './http'
import type { ApiResponse } from './types'

export interface HealthStatus {
  status: string
  application: string
  profile: string
}

export const getHealth = () => http.get<ApiResponse<HealthStatus>>('/health')
