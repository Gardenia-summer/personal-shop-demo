<template>
  <AppLayout>
    <section class="result-heading">
      <p class="section-label">MockPay</p>
      <h1>支付结果</h1>
    </section>

    <div v-loading="loading" class="result-state">
      <el-result
        v-if="loadFailed"
        icon="warning"
        title="支付结果不可用"
        sub-title="未找到对应的支付记录"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/orders')">查看订单列表</el-button>
        </template>
      </el-result>

      <el-result
        v-else-if="payment"
        :icon="resultMeta.icon"
        :title="resultMeta.title"
        :sub-title="`支付单号：${payment.paymentNo}`"
      >
        <template #extra>
          <div class="result-summary">
            <div>
              <span>订单号</span>
              <strong>{{ payment.orderNo }}</strong>
            </div>
            <div>
              <span>支付金额</span>
              <strong>¥{{ formatPrice(payment.amount) }}</strong>
            </div>
            <div>
              <span>支付状态</span>
              <strong>{{ resultMeta.title }}</strong>
            </div>
          </div>
          <div class="result-actions">
            <el-button @click="router.push('/orders')">订单列表</el-button>
            <el-button type="primary" @click="router.push(`/orders/${payment.orderNo}`)">
              查看订单
            </el-button>
            <el-button
              v-if="payment.orderStatus === 'PENDING_PAYMENT'"
              type="warning"
              plain
              @click="returnToMockPay"
            >
              返回 MockPay
            </el-button>
          </div>
        </template>
      </el-result>
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import AppLayout from '@/components/AppLayout.vue'
import { getPayment, type Payment } from '@/api/payments'
import { getApiErrorMessage } from '@/utils/apiError'

const route = useRoute()
const router = useRouter()
const payment = ref<Payment | null>(null)
const loading = ref(false)
const loadFailed = ref(false)

const resultMeta = computed(() => {
  switch (payment.value?.status) {
    case 'SUCCESS':
      return { icon: 'success' as const, title: '支付成功' }
    case 'FAILED':
      return { icon: 'error' as const, title: '支付失败' }
    case 'TIMEOUT':
      return { icon: 'warning' as const, title: '支付超时' }
    case 'CLOSED':
      return { icon: 'info' as const, title: '支付单已关闭' }
    default:
      return { icon: 'info' as const, title: '等待支付' }
  }
})

const formatPrice = (value: number) => Number(value).toFixed(2)

const loadResult = async () => {
  const paymentNo = typeof route.query.paymentNo === 'string' ? route.query.paymentNo : ''
  if (!paymentNo) {
    loadFailed.value = true
    return
  }

  loading.value = true
  try {
    const response = await getPayment(paymentNo)
    payment.value = response.data.data
  } catch (error) {
    loadFailed.value = true
    ElMessage.error(getApiErrorMessage(error, '支付结果加载失败'))
  } finally {
    loading.value = false
  }
}

const returnToMockPay = () => {
  if (!payment.value) return
  void router.push({
    name: 'mock-pay',
    query: {
      orderNo: payment.value.orderNo,
      paymentNo: payment.value.paymentNo
    }
  })
}

onMounted(() => {
  void loadResult()
})
</script>

<style scoped>
.result-heading {
  margin-bottom: 20px;
}

.result-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.result-state {
  min-height: 420px;
}

.result-state :deep(.el-result) {
  padding-top: 24px;
}

.result-summary {
  width: min(100%, 620px);
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1px;
  margin: 0 auto;
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #dfe4eb;
}

.result-summary > div {
  min-width: 0;
  padding: 16px;
  background: #ffffff;
}

.result-summary span,
.result-summary strong {
  display: block;
}

.result-summary span {
  color: #748092;
  font-size: 12px;
}

.result-summary strong {
  margin-top: 7px;
  overflow-wrap: anywhere;
}

.result-actions {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-top: 20px;
}

.result-actions .el-button {
  margin-left: 0;
}

@media (max-width: 600px) {
  .result-summary,
  .result-actions {
    grid-template-columns: 1fr;
  }

  .result-summary {
    display: grid;
  }

  .result-actions {
    display: grid;
  }

  .result-actions .el-button {
    width: 100%;
  }
}
</style>
