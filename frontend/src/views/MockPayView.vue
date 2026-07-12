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

      <template v-else-if="order && payment">
        <el-alert
          title="MockPay 演示环境，不会产生真实交易"
          type="warning"
          :closable="false"
          show-icon
        />

        <section class="payment-panel">
          <div class="payment-overview">
            <div class="payment-mark">
              <CreditCard :size="28" aria-hidden="true" />
            </div>
            <div class="payment-title">
              <span>订单应付金额</span>
              <strong>¥{{ formatPrice(payment.amount) }}</strong>
            </div>
            <el-tag :type="paymentTagType">{{ paymentStatusLabel }}</el-tag>
          </div>

          <dl class="payment-facts">
            <div>
              <dt>订单号</dt>
              <dd>{{ order.orderNo }}</dd>
            </div>
            <div>
              <dt>支付单号</dt>
              <dd>{{ payment.paymentNo }}</dd>
            </div>
            <div>
              <dt>支付渠道</dt>
              <dd>{{ payment.provider }}</dd>
            </div>
            <div>
              <dt>订单状态</dt>
              <dd><OrderStatusTag :status="order.status" /></dd>
            </div>
          </dl>

          <div class="order-summary">
            <div class="summary-heading">
              <h2>订单摘要</h2>
              <RouterLink :to="`/orders/${order.orderNo}`">查看订单</RouterLink>
            </div>
            <div class="summary-items">
              <div v-for="item in order.items" :key="item.id" class="summary-item">
                <div class="summary-image">
                  <ProductImage :src="item.productImage" :alt="item.productName" />
                </div>
                <div>
                  <strong>{{ item.productName }}</strong>
                  <span>¥{{ formatPrice(item.unitPrice) }} × {{ item.quantity }}</span>
                </div>
                <strong>¥{{ formatPrice(item.subtotal) }}</strong>
              </div>
            </div>
          </div>

          <div class="payment-actions">
            <el-button
              type="primary"
              :loading="activeAction === 'SUCCESS'"
              :disabled="Boolean(activeAction) || !canSuccess"
              @click="runMockPayment('SUCCESS')"
            >
              <CircleCheck :size="18" aria-hidden="true" />
              模拟支付成功
            </el-button>
            <el-button
              plain
              type="danger"
              :loading="activeAction === 'FAILED'"
              :disabled="Boolean(activeAction) || !canFail"
              @click="runMockPayment('FAILED')"
            >
              <CircleX :size="18" aria-hidden="true" />
              模拟支付失败
            </el-button>
            <el-button
              plain
              type="warning"
              :loading="activeAction === 'TIMEOUT'"
              :disabled="Boolean(activeAction) || !canTimeout"
              @click="runMockPayment('TIMEOUT')"
            >
              <Clock3 :size="18" aria-hidden="true" />
              模拟支付超时
            </el-button>
          </div>
        </section>
      </template>
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleCheck, CircleX, Clock3, CreditCard } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import ProductImage from '@/components/ProductImage.vue'
import { getOrder, type OrderDetail } from '@/api/orders'
import {
  getPayment,
  mockPaymentFail,
  mockPaymentSuccess,
  mockPaymentTimeout,
  type Payment
} from '@/api/payments'
import { getApiErrorMessage } from '@/utils/apiError'

type MockAction = 'SUCCESS' | 'FAILED' | 'TIMEOUT'

const route = useRoute()
const router = useRouter()
const order = ref<OrderDetail | null>(null)
const payment = ref<Payment | null>(null)
const loading = ref(false)
const invalidPayment = ref(false)
const activeAction = ref<MockAction | null>(null)

const formatPrice = (value: number) => Number(value).toFixed(2)

const paymentStatusLabel = computed(() => {
  switch (payment.value?.status) {
    case 'INIT':
      return '已创建'
    case 'SUCCESS':
      return '支付成功'
    case 'FAILED':
      return '支付失败'
    case 'TIMEOUT':
      return '支付超时'
    case 'CLOSED':
      return '已关闭'
    default:
      return '未知状态'
  }
})

const paymentTagType = computed(() => {
  switch (payment.value?.status) {
    case 'SUCCESS':
      return 'success'
    case 'FAILED':
      return 'danger'
    case 'TIMEOUT':
      return 'warning'
    default:
      return 'info'
  }
})

const orderPending = computed(() => order.value?.status === 'PENDING_PAYMENT')
const canSuccess = computed(() => orderPending.value
  && ['INIT', 'FAILED', 'TIMEOUT'].includes(payment.value?.status ?? ''))
const canFail = computed(() => orderPending.value
  && ['INIT', 'FAILED'].includes(payment.value?.status ?? ''))
const canTimeout = computed(() => orderPending.value
  && ['INIT', 'TIMEOUT'].includes(payment.value?.status ?? ''))

const loadPayment = async () => {
  const orderNo = typeof route.query.orderNo === 'string' ? route.query.orderNo : ''
  const paymentNo = typeof route.query.paymentNo === 'string' ? route.query.paymentNo : ''
  if (!orderNo || !paymentNo) {
    invalidPayment.value = true
    return
  }

  loading.value = true
  try {
    const [orderResponse, paymentResponse] = await Promise.all([
      getOrder(orderNo),
      getPayment(paymentNo)
    ])
    const loadedOrder = orderResponse.data.data
    const loadedPayment = paymentResponse.data.data
    if (loadedOrder.paymentNo !== paymentNo || loadedPayment.orderNo !== orderNo) {
      invalidPayment.value = true
      return
    }
    order.value = loadedOrder
    payment.value = loadedPayment
  } catch (error) {
    invalidPayment.value = true
    ElMessage.error(getApiErrorMessage(error, '支付信息加载失败'))
  } finally {
    loading.value = false
  }
}

const runMockPayment = async (action: MockAction) => {
  if (!payment.value) return
  activeAction.value = action
  try {
    const payload = {
      paymentNo: payment.value.paymentNo,
      amount: payment.value.amount
    }
    const request = action === 'SUCCESS'
      ? mockPaymentSuccess(payload)
      : action === 'FAILED'
        ? mockPaymentFail(payload)
        : mockPaymentTimeout(payload)
    const response = await request
    const result = response.data.data
    await router.replace({
      name: 'payment-result',
      query: {
        paymentNo: result.payment.paymentNo,
        idempotent: String(result.idempotent)
      }
    })
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '模拟支付处理失败'))
  } finally {
    activeAction.value = null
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
  min-height: 430px;
}

.payment-panel {
  width: min(100%, 820px);
  margin: 22px auto 0;
  padding: 26px;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.payment-overview {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 18px;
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

.payment-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px 26px;
  margin: 22px 0 0;
  padding-top: 22px;
  border-top: 1px solid #e3e7ed;
}

.payment-facts dt {
  color: #748092;
  font-size: 13px;
}

.payment-facts dd {
  min-width: 0;
  margin: 7px 0 0;
  overflow-wrap: anywhere;
  font-size: 14px;
  font-weight: 650;
}

.order-summary {
  margin-top: 24px;
  padding-top: 22px;
  border-top: 1px solid #e3e7ed;
}

.summary-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.summary-heading h2 {
  margin: 0;
  font-size: 18px;
}

.summary-heading a {
  color: #337ecc;
  font-size: 14px;
  text-decoration: none;
}

.summary-items {
  margin-top: 12px;
  border: 1px solid #e1e5eb;
  border-radius: 6px;
}

.summary-item {
  min-height: 72px;
  display: grid;
  grid-template-columns: 48px minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 11px 13px;
}

.summary-item + .summary-item {
  border-top: 1px solid #e4e8ee;
}

.summary-image {
  width: 48px;
  height: 48px;
  overflow: hidden;
  border-radius: 5px;
}

.summary-item > div:nth-child(2) {
  min-width: 0;
}

.summary-item strong,
.summary-item span {
  display: block;
}

.summary-item > div strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.summary-item span {
  margin-top: 5px;
  color: #748092;
  font-size: 12px;
}

.summary-item > strong {
  color: #c33f33;
}

.payment-actions {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
  margin-top: 24px;
}

.payment-actions .el-button {
  width: 100%;
  margin-left: 0;
}

.payment-actions :deep(.el-button > span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

@media (max-width: 620px) {
  .payment-panel {
    padding: 20px;
  }

  .payment-overview {
    grid-template-columns: auto minmax(0, 1fr);
  }

  .payment-overview > .el-tag {
    grid-column: 1 / -1;
    justify-self: start;
  }

  .payment-facts,
  .payment-actions {
    grid-template-columns: 1fr;
  }
}
</style>
