import type { OrderStatus } from '@/api/orders'

export const orderStatusOptions: Array<{ label: string; value: OrderStatus }> = [
  { label: '待支付', value: 'PENDING_PAYMENT' },
  { label: '已支付', value: 'PAID' },
  { label: '已发货', value: 'SHIPPED' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已退款', value: 'REFUNDED' }
]

export const getOrderStatusLabel = (status: OrderStatus) =>
  orderStatusOptions.find((option) => option.value === status)?.label ?? status

export const getOrderStatusTagType = (status: OrderStatus) => {
  switch (status) {
    case 'PENDING_PAYMENT':
      return 'warning'
    case 'PAID':
    case 'SHIPPED':
      return 'primary'
    case 'COMPLETED':
      return 'success'
    case 'REFUNDED':
      return 'danger'
    default:
      return 'info'
  }
}
