<template>
  <AppLayout>
    <section class="mock-pay-heading">
      <p class="section-label">MockPay</p>
      <h1>模拟收银台</h1>
    </section>

    <div v-loading="loading" class="mock-pay-state">
      <el-result
        v-if="invalidPayment"
        icon="warning"
        title="支付信息不可用"
        sub-title="订单号或支付单号不匹配"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/orders')">返回订单列表</el-button>
        </template>
      </el-result>

      <template v-else-if="order">
        <el-alert
          title="MockPay 演示环境，不会产生真实交易"
          type="warning"
          :closable="false"
          show-icon
        />

        <section class="payment-panel">
          <div class="payment-mark">
            <CreditCard :size="28" aria-hidden="true" />
          </div>
          <div class="payment-title">
            <span>订单应付金额</span>
            <strong>¥{{ formatPrice(order.payAmount) }}</strong>
          </div>
          <OrderStatusTag :status="order.status" />

          <dl>
            <div>
              <dt>订单号</dt>
              <dd>{{ order.orderNo }}</dd>
            </div>
            <div>
              <dt>支付单号</dt>
              <dd>{{ order.paymentNo }}</dd>
            </div>
            <div>
              <dt>支付渠道</dt>
              <dd>{{ order.paymentProvider }}</dd>
            </div>
            <div>
              <dt>支付状态</dt>
              <dd>{{ order.paymentStatus }}</dd>
            </div>
          </dl>

          <div class="payment-actions">
            <el-button @click="router.push(`/orders/${order.orderNo}`)">查看订单</el-button>
            <el-button
              v-if="order.status === 'PENDING_PAYMENT'"
              plain
              type="danger"
              @click="cancelPendingOrder"
            >
              取消订单
            </el-button>
          </div>
        </section>
      </template>
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CreditCard } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import { cancelOrder, getOrder, type OrderDetail } from '@/api/orders'
import { getApiErrorMessage } from '@/utils/apiError'

const route = useRoute()
const router = useRouter()
const order = ref<OrderDetail | null>(null)
const loading = ref(false)
const invalidPayment = ref(false)

const formatPrice = (value: number) => Number(value).toFixed(2)

const loadPayment = async () => {
  const orderNo = typeof route.query.orderNo === 'string' ? route.query.orderNo : ''
  const paymentNo = typeof route.query.paymentNo === 'string' ? route.query.paymentNo : ''
  if (!orderNo || !paymentNo) {
    invalidPayment.value = true
    return
  }

  loading.value = true
  try {
    const response = await getOrder(orderNo)
    if (response.data.data.paymentNo !== paymentNo) {
      invalidPayment.value = true
      return
    }
    order.value = response.data.data
  } catch (error) {
    invalidPayment.value = true
    ElMessage.error(getApiErrorMessage(error, '支付信息加载失败'))
  } finally {
    loading.value = false
  }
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

onMounted(() => {
  void loadPayment()
})
</script>

<style scoped>
.mock-pay-heading {
  margin-bottom: 22px;
}

.mock-pay-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.mock-pay-state {
  min-height: 400px;
}

.payment-panel {
  width: min(100%, 720px);
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 18px;
  margin: 22px auto 0;
  padding: 26px;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.payment-mark {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  border-radius: 7px;
  color: #a6382f;
  background: #fbecea;
}

.payment-title span,
.payment-title strong {
  display: block;
}

.payment-title span {
  color: #697386;
  font-size: 13px;
}

.payment-title strong {
  margin-top: 5px;
  color: #c33f33;
  font-size: 28px;
}

.payment-panel dl {
  grid-column: 1 / -1;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px 26px;
  margin: 8px 0 0;
  padding-top: 22px;
  border-top: 1px solid #e3e7ed;
}

.payment-panel dt {
  color: #748092;
  font-size: 13px;
}

.payment-panel dd {
  margin: 7px 0 0;
  overflow-wrap: anywhere;
  font-size: 14px;
  font-weight: 650;
}

.payment-actions {
  grid-column: 1 / -1;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 8px;
}

.payment-actions .el-button {
  margin-left: 0;
}

@media (max-width: 560px) {
  .payment-panel {
    grid-template-columns: auto minmax(0, 1fr);
    padding: 20px;
  }

  .payment-panel > .el-tag {
    grid-column: 1 / -1;
    justify-self: start;
  }

  .payment-panel dl {
    grid-template-columns: 1fr;
  }

  .payment-actions {
    display: grid;
    grid-template-columns: 1fr;
  }

  .payment-actions .el-button {
    width: 100%;
  }
}
</style>
