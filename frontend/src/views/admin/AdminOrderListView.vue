<template>
  <AppLayout>
    <section class="admin-heading">
      <div>
        <p class="section-label">后台管理</p>
        <h1>订单管理</h1>
        <p>共 {{ total }} 笔订单</p>
      </div>
    </section>

    <section class="admin-filters" aria-label="后台订单筛选">
      <el-input
        v-model="orderNoKeyword"
        clearable
        placeholder="搜索订单号"
        :prefix-icon="Search"
        @keyup.enter="searchOrders"
      />
      <el-select v-model="statusFilter" clearable placeholder="全部状态">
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

    <section class="order-table-wrap">
      <el-table v-loading="loading" :data="orders" row-key="orderNo">
        <el-table-column label="订单号" min-width="260">
          <template #default="{ row }">
            <div class="order-number-cell">
              <strong>{{ row.orderNo }}</strong>
              <span>{{ formatDateTime(row.createdAt) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="用户" min-width="130">
          <template #default="{ row }">
            <div class="user-cell">
              <strong>{{ row.username || '未知用户' }}</strong>
              <span>ID {{ row.userId }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <OrderStatusTag :status="row.status" />
          </template>
        </el-table-column>

        <el-table-column label="商品" width="110">
          <template #default="{ row }">{{ row.itemCount }} 种 / {{ row.totalQuantity }} 件</template>
        </el-table-column>

        <el-table-column label="应付金额" width="120">
          <template #default="{ row }">
            <strong class="amount">¥{{ formatPrice(row.payAmount) }}</strong>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-tooltip content="查看订单" placement="top">
              <el-button
                circle
                aria-label="查看订单"
                @click="router.push(`/admin/orders/${row.orderNo}`)"
              >
                <Eye :size="16" />
              </el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <div v-if="total > 0" class="admin-pagination">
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
import { ElMessage } from 'element-plus'
import { Eye, Search } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import {
  getAdminOrders,
  type OrderStatus,
  type OrderSummary
} from '@/api/orders'
import { getApiErrorMessage } from '@/utils/apiError'
import { orderStatusOptions } from '@/utils/orderStatus'

const router = useRouter()
const orders = ref<OrderSummary[]>([])
const orderNoKeyword = ref('')
const statusFilter = ref<OrderStatus>()
const currentPage = ref(1)
const pageSize = 10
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
    const response = await getAdminOrders({
      page: currentPage.value,
      size: pageSize,
      status: statusFilter.value,
      orderNo: orderNoKeyword.value.trim() || undefined
    })
    orders.value = response.data.data.records
    total.value = response.data.data.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '后台订单列表加载失败'))
  } finally {
    loading.value = false
  }
}

const searchOrders = () => {
  currentPage.value = 1
  void loadOrders()
}

const resetFilters = () => {
  orderNoKeyword.value = ''
  statusFilter.value = undefined
  currentPage.value = 1
  void loadOrders()
}

onMounted(() => {
  void loadOrders()
})
</script>

<style scoped>
.admin-heading {
  margin-bottom: 22px;
}

.admin-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.admin-heading p:last-child {
  margin: 8px 0 0;
  color: #697386;
}

.admin-filters {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 190px auto auto;
  gap: 10px;
  padding: 16px;
  border: 1px solid #dfe4eb;
  border-bottom: 0;
  border-radius: 7px 7px 0 0;
  background: #ffffff;
}

.admin-filters .el-button {
  margin-left: 0;
}

.order-table-wrap {
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 0 0 7px 7px;
  background: #ffffff;
}

.order-number-cell strong,
.order-number-cell span,
.user-cell strong,
.user-cell span {
  display: block;
}

.order-number-cell strong {
  overflow-wrap: anywhere;
}

.order-number-cell span,
.user-cell span {
  margin-top: 6px;
  color: #778092;
  font-size: 12px;
}

.amount {
  color: #c33f33;
}

.admin-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 22px;
}

@media (max-width: 760px) {
  .admin-filters {
    grid-template-columns: 1fr;
  }

  .admin-filters .el-button {
    width: 100%;
  }
}
</style>
