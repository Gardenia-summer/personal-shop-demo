import { http } from './http'

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

export interface HealthStatus {
  status: string
  application: string
  profile: string
}

export const getHealth = () => http.get<ApiResponse<HealthStatus>>('/health')
