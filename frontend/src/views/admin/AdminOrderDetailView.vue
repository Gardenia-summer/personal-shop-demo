<template>
  <AppLayout>
    <el-button class="back-button" text @click="router.push('/admin/orders')">
      <ArrowLeft :size="18" />
      返回订单管理
    </el-button>

    <div v-loading="loading" class="detail-state">
      <el-result v-if="notFound" icon="warning" title="订单不存在">
        <template #extra>
          <el-button type="primary" @click="router.push('/admin/orders')">返回订单管理</el-button>
        </template>
      </el-result>

      <template v-else-if="order">
        <section class="detail-heading">
          <div>
            <p class="section-label">后台订单详情</p>
            <h1>{{ order.orderNo }}</h1>
            <p>{{ order.username || '未知用户' }} · 用户 ID {{ order.userId }}</p>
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
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import OrderDetailContent from '@/components/OrderDetailContent.vue'
import { getAdminOrder, type OrderDetail } from '@/api/orders'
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
    const response = await getAdminOrder(orderNo)
    order.value = response.data.data
  } catch (error) {
    if (getApiErrorStatus(error) === 404) {
      notFound.value = true
    } else {
      ElMessage.error(getApiErrorMessage(error, '后台订单详情加载失败'))
    }
  } finally {
    loading.value = false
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
  margin-bottom: 24px;
}

.detail-heading h1 {
  margin: 0;
  overflow-wrap: anywhere;
  font-size: 25px;
  letter-spacing: 0;
}

.detail-heading p:last-child {
  margin: 9px 0 0;
  color: #697386;
}
</style>
