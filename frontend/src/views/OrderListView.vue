<template>
  <AppLayout>
    <section class="orders-heading">
      <div>
        <p class="section-label">个人中心</p>
        <h1>我的订单</h1>
        <p>共 {{ total }} 笔订单</p>
      </div>
      <el-button @click="router.push('/products')">继续购物</el-button>
    </section>

    <section class="order-filters" aria-label="订单筛选">
      <el-select v-model="statusFilter" clearable placeholder="全部订单状态">
        <el-option
          v-for="option in orderStatusOptions"
          :key="option.value"
          :label="option.label"
          :value="option.value"
        />
      </el-select>
      <el-button type="primary" @click="searchOrders">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
    </section>

    <section v-loading="loading" class="orders-content">
      <div v-if="orders.length" class="order-list">
        <article v-for="order in orders" :key="order.orderNo" class="order-card">
          <header class="order-card-header">
            <div>
              <strong>订单 {{ order.orderNo }}</strong>
              <span>{{ formatDateTime(order.createdAt) }}</span>
            </div>
            <OrderStatusTag :status="order.status" />
          </header>

          <div class="order-card-body">
            <div class="order-product">
              <div class="order-image">
                <ProductImage :src="order.firstProductImage" :alt="order.firstProductName || '订单商品'" />
              </div>
              <div>
                <strong>{{ order.firstProductName || '订单商品' }}</strong>
                <span>{{ order.itemCount }} 种商品，共 {{ order.totalQuantity }} 件</span>
              </div>
            </div>

            <div class="order-amount">
              <span>应付金额</span>
              <strong>¥{{ formatPrice(order.payAmount) }}</strong>
            </div>

            <div class="order-actions">
              <el-button @click="router.push(`/orders/${order.orderNo}`)">查看详情</el-button>
              <el-button
                v-if="order.status === 'PENDING_PAYMENT'"
                plain
                type="danger"
                @click="cancelPendingOrder(order)"
              >
                取消订单
              </el-button>
              <el-button
                v-if="order.status === 'PENDING_PAYMENT'"
                type="primary"
                @click="goToMockPay(order)"
              >
                继续支付
              </el-button>
            </div>
          </div>
        </article>
      </div>

      <el-empty v-else-if="!loading" description="暂无订单">
        <el-button type="primary" @click="router.push('/products')">浏览商品</el-button>
      </el-empty>
    </section>

    <div v-if="total > 0" class="orders-pagination">
      <el-pagination
        v-model:current-page="currentPage"
        background
        layout="prev, pager, next"
        :page-size="pageSize"
        :total="total"
        @current-change="loadOrders"
      />
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import AppLayout from '@/components/AppLayout.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import ProductImage from '@/components/ProductImage.vue'
import {
  cancelOrder,
  getOrders,
  type OrderStatus,
  type OrderSummary
} from '@/api/orders'
import { getApiErrorMessage } from '@/utils/apiError'
import { orderStatusOptions } from '@/utils/orderStatus'

const router = useRouter()
const orders = ref<OrderSummary[]>([])
const statusFilter = ref<OrderStatus>()
const currentPage = ref(1)
const pageSize = 8
const total = ref(0)
const loading = ref(false)

const formatPrice = (value: number) => Number(value).toFixed(2)

const formatDateTime = (value: string) => new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hour12: false
}).format(new Date(value))

const loadOrders = async () => {
  loading.value = true
  try {
    const response = await getOrders({
      page: currentPage.value,
      size: pageSize,
      status: statusFilter.value
    })
    orders.value = response.data.data.records
    total.value = response.data.data.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '订单列表加载失败'))
  } finally {
    loading.value = false
  }
}

const searchOrders = () => {
  currentPage.value = 1
  void loadOrders()
}

const resetFilters = () => {
  statusFilter.value = undefined
  currentPage.value = 1
  void loadOrders()
}

const goToMockPay = (order: OrderSummary) => {
  void router.push({
    name: 'mock-pay',
    query: { orderNo: order.orderNo, paymentNo: order.paymentNo }
  })
}

const cancelPendingOrder = async (order: OrderSummary) => {
  try {
    await ElMessageBox.confirm('确定取消这笔待支付订单吗？', '取消订单', {
      type: 'warning',
      confirmButtonText: '取消订单',
      cancelButtonText: '暂不取消'
    })
    await cancelOrder(order.orderNo)
    ElMessage.success('订单已取消')
    await loadOrders()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(getApiErrorMessage(error, '订单取消失败'))
    }
  }
}

onMounted(() => {
  void loadOrders()
})
</script>

<style scoped>
.orders-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.orders-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.orders-heading p:last-child {
  margin: 8px 0 0;
  color: #697386;
}

.order-filters {
  display: grid;
  grid-template-columns: 220px auto auto;
  justify-content: start;
  gap: 10px;
  margin-bottom: 18px;
}

.order-filters .el-button {
  margin-left: 0;
}

.orders-content {
  min-height: 320px;
}

.order-list {
  display: grid;
  gap: 14px;
}

.order-card {
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.order-card-header {
  min-height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 18px;
  border-bottom: 1px solid #e4e8ee;
  background: #f8f9fb;
}

.order-card-header strong,
.order-card-header span {
  display: block;
}

.order-card-header strong {
  overflow-wrap: anywhere;
  font-size: 14px;
}

.order-card-header span {
  margin-top: 5px;
  color: #748092;
  font-size: 12px;
}

.order-card-body {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 150px auto;
  align-items: center;
  gap: 22px;
  padding: 16px 18px;
}

.order-product {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 14px;
}

.order-image {
  width: 68px;
  height: 68px;
  flex: 0 0 68px;
  overflow: hidden;
  border-radius: 6px;
}

.order-product strong,
.order-product span,
.order-amount span,
.order-amount strong {
  display: block;
}

.order-product strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-product span,
.order-amount span {
  margin-top: 6px;
  color: #748092;
  font-size: 12px;
}

.order-amount strong {
  margin-top: 5px;
  color: #c33f33;
  font-size: 19px;
}

.order-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.order-actions .el-button {
  margin-left: 0;
}

.orders-pagination {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

@media (max-width: 900px) {
  .order-card-body {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .order-actions {
    grid-column: 1 / -1;
    justify-content: flex-start;
  }
}

@media (max-width: 560px) {
  .orders-heading,
  .order-card-header {
    align-items: stretch;
    flex-direction: column;
  }

  .orders-heading .el-button,
  .order-filters .el-button,
  .order-actions .el-button {
    width: 100%;
  }

  .order-filters,
  .order-card-body {
    grid-template-columns: 1fr;
  }

  .order-actions {
    display: grid;
    grid-column: auto;
    grid-template-columns: 1fr;
  }
}
</style>
