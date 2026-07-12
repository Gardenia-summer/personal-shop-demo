<template>
  <AppLayout>
    <el-button class="back-button" text @click="router.push('/orders')">
      <ArrowLeft :size="18" />
      返回订单列表
    </el-button>

    <div v-loading="loading" class="detail-state">
      <el-result v-if="notFound" icon="warning" title="订单不存在">
        <template #extra>
          <el-button type="primary" @click="router.push('/orders')">查看我的订单</el-button>
        </template>
      </el-result>

      <template v-else-if="order">
        <section class="detail-heading">
          <div>
            <p class="section-label">订单详情</p>
            <h1>{{ order.orderNo }}</h1>
          </div>
          <div class="heading-actions">
            <el-button
              v-if="order.status === 'SHIPPED'"
              type="success"
              @click="confirmReceipt"
            >
              <PackageCheck :size="18" aria-hidden="true" />
              确认收货
            </el-button>
            <el-button
              v-if="order.status === 'PENDING_PAYMENT'"
              plain
              type="danger"
              @click="cancelPendingOrder"
            >
              取消订单
            </el-button>
            <el-button
              v-if="order.status === 'PENDING_PAYMENT'"
              type="primary"
              @click="goToMockPay"
            >
              继续支付
            </el-button>
          </div>
        </section>

        <OrderDetailContent :order="order" />
      </template>
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, PackageCheck } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import OrderDetailContent from '@/components/OrderDetailContent.vue'
import { cancelOrder, confirmOrder, getOrder, type OrderDetail } from '@/api/orders'
import { getApiErrorMessage, getApiErrorStatus } from '@/utils/apiError'

const route = useRoute()
const router = useRouter()
const order = ref<OrderDetail | null>(null)
const loading = ref(false)
const notFound = ref(false)

const loadOrder = async () => {
  const orderNo = String(route.params.orderNo || '')
  if (!orderNo) {
    notFound.value = true
    return
  }

  loading.value = true
  try {
    const response = await getOrder(orderNo)
    order.value = response.data.data
  } catch (error) {
    if (getApiErrorStatus(error) === 404) {
      notFound.value = true
    } else {
      ElMessage.error(getApiErrorMessage(error, '订单详情加载失败'))
    }
  } finally {
    loading.value = false
  }
}

const goToMockPay = () => {
  if (!order.value) return
  void router.push({
    name: 'mock-pay',
    query: { orderNo: order.value.orderNo, paymentNo: order.value.paymentNo }
  })
}

const cancelPendingOrder = async () => {
  if (!order.value) return
  try {
    await ElMessageBox.confirm('确定取消这笔待支付订单吗？', '取消订单', {
      type: 'warning',
      confirmButtonText: '取消订单',
      cancelButtonText: '暂不取消'
    })
    const response = await cancelOrder(order.value.orderNo)
    order.value = response.data.data
    ElMessage.success('订单已取消')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(getApiErrorMessage(error, '订单取消失败'))
    }
  }
}

const confirmReceipt = async () => {
  if (!order.value) return
  try {
    await ElMessageBox.confirm('确认已经收到该订单的全部商品吗？', '确认收货', {
      type: 'warning',
      confirmButtonText: '确认收货',
      cancelButtonText: '暂不确认'
    })
    const response = await confirmOrder(order.value.orderNo)
    order.value = response.data.data
    ElMessage.success('确认收货成功')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(getApiErrorMessage(error, '确认收货失败'))
    }
  }
}

onMounted(() => {
  void loadOrder()
})
</script>

<style scoped>
.back-button {
  margin: -6px 0 20px;
}

.back-button :deep(span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.detail-state {
  min-height: 400px;
}

.detail-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 24px;
}

.detail-heading h1 {
  margin: 0;
  overflow-wrap: anywhere;
  font-size: 25px;
  letter-spacing: 0;
}

.heading-actions {
  display: flex;
  gap: 8px;
}

.heading-actions .el-button {
  margin-left: 0;
}

.heading-actions :deep(.el-button > span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

@media (max-width: 620px) {
  .detail-heading,
  .heading-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .heading-actions .el-button {
    width: 100%;
  }
}
</style>
