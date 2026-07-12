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
          <div class="heading-actions">
            <el-button
              v-if="order.status === 'PAID'"
              type="primary"
              @click="openShippingDialog"
            >
              <Truck :size="18" aria-hidden="true" />
              发货
            </el-button>
          </div>
        </section>

        <OrderDetailContent :order="order" />
      </template>
    </div>

    <el-dialog
      v-model="shippingDialogVisible"
      title="订单发货"
      width="min(92vw, 520px)"
      :close-on-click-modal="false"
      :close-on-press-escape="!shipping"
      :show-close="!shipping"
    >
      <el-form
        ref="shippingFormRef"
        :model="shippingForm"
        :rules="shippingRules"
        label-position="top"
      >
        <el-form-item label="物流公司" prop="shippingCompany">
          <el-input
            v-model="shippingForm.shippingCompany"
            maxlength="100"
            placeholder="例如：顺丰速运"
          />
        </el-form-item>
        <el-form-item label="物流单号" prop="trackingNo">
          <el-input
            v-model="shippingForm.trackingNo"
            maxlength="100"
            placeholder="请输入物流单号"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button :disabled="shipping" @click="shippingDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="shipping" @click="submitShipping">
          确认发货
        </el-button>
      </template>
    </el-dialog>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { ArrowLeft, Truck } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import OrderDetailContent from '@/components/OrderDetailContent.vue'
import { getAdminOrder, shipAdminOrder, type OrderDetail } from '@/api/orders'
import { getApiErrorMessage, getApiErrorStatus } from '@/utils/apiError'

const route = useRoute()
const router = useRouter()
const order = ref<OrderDetail | null>(null)
const loading = ref(false)
const notFound = ref(false)
const shippingDialogVisible = ref(false)
const shipping = ref(false)
const shippingFormRef = ref<FormInstance>()
const shippingForm = reactive({
  shippingCompany: '',
  trackingNo: ''
})

const shippingRules: FormRules<typeof shippingForm> = {
  shippingCompany: [
    { required: true, message: '请输入物流公司', trigger: 'blur' },
    { max: 100, message: '物流公司不能超过 100 个字符', trigger: 'blur' }
  ],
  trackingNo: [
    { required: true, message: '请输入物流单号', trigger: 'blur' },
    { max: 100, message: '物流单号不能超过 100 个字符', trigger: 'blur' }
  ]
}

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

const openShippingDialog = () => {
  shippingForm.shippingCompany = ''
  shippingForm.trackingNo = ''
  shippingDialogVisible.value = true
  shippingFormRef.value?.clearValidate()
}

const submitShipping = async () => {
  if (!order.value || !shippingFormRef.value) return
  const valid = await shippingFormRef.value.validate().catch(() => false)
  if (!valid) return

  shipping.value = true
  try {
    const response = await shipAdminOrder(order.value.orderNo, {
      shippingCompany: shippingForm.shippingCompany.trim(),
      trackingNo: shippingForm.trackingNo.trim()
    })
    order.value = response.data.data
    shippingDialogVisible.value = false
    ElMessage.success('订单发货成功')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '订单发货失败'))
  } finally {
    shipping.value = false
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

.detail-heading p:last-child {
  margin: 9px 0 0;
  color: #697386;
}

.heading-actions :deep(.el-button > span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

@media (max-width: 620px) {
  .detail-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .heading-actions .el-button {
    width: 100%;
  }
}
</style>
