<template>
  <AppLayout>
    <section class="admin-heading">
      <div>
        <p class="section-label">后台管理</p>
        <h1>商品管理</h1>
        <p>共 {{ total }} 条未删除商品记录</p>
      </div>
      <el-button type="primary" @click="router.push('/admin/products/create')">
        <Plus :size="18" />
        新增商品
      </el-button>
    </section>

    <section class="admin-filters" aria-label="后台商品筛选">
      <el-input
        v-model="keyword"
        clearable
        placeholder="搜索商品名称或副标题"
        :prefix-icon="Search"
        @keyup.enter="searchProducts"
      />
      <el-select v-model="statusFilter" clearable placeholder="全部状态">
        <el-option
          v-for="option in statusOptions"
          :key="option.value"
          :label="option.label"
          :value="option.value"
        />
      </el-select>
      <el-button type="primary" @click="searchProducts">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
    </section>

    <section class="product-table-wrap">
      <el-table v-loading="loading" :data="products" row-key="id">
        <el-table-column label="商品" min-width="260">
          <template #default="{ row }">
            <div class="table-product">
              <ProductImage :src="row.coverImage" :alt="row.name" compact />
              <div>
                <strong>{{ row.name }}</strong>
                <span>{{ row.categoryName || '未分类' }}</span>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="价格" width="110">
          <template #default="{ row }">¥{{ formatPrice(row.price) }}</template>
        </el-table-column>

        <el-table-column label="库存" width="190">
          <template #default="{ row }">
            <div class="stock-editor">
              <el-input-number
                v-model="stockDrafts[row.id]"
                :min="0"
                :step="1"
                size="small"
                controls-position="right"
              />
              <el-tooltip content="保存库存" placement="top">
                <el-button
                  circle
                  size="small"
                  aria-label="保存库存"
                  @click="saveStock(row)"
                >
                  <Save :size="15" />
                </el-button>
              </el-tooltip>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="155">
          <template #default="{ row }">
            <el-select
              :model-value="row.status"
              size="small"
              @change="handleStatusChange(row, $event)"
            >
              <el-option
                v-for="option in statusOptions"
                :key="option.value"
                :label="option.label"
                :value="option.value"
              />
            </el-select>
          </template>
        </el-table-column>

        <el-table-column label="排序" prop="sort" width="80" />

        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-tooltip content="编辑商品" placement="top">
                <el-button
                  circle
                  aria-label="编辑商品"
                  @click="router.push(`/admin/products/${row.id}/edit`)"
                >
                  <Pencil :size="16" />
                </el-button>
              </el-tooltip>
              <el-tooltip content="删除商品" placement="top">
                <el-button
                  circle
                  type="danger"
                  plain
                  aria-label="删除商品"
                  @click="removeProduct(row)"
                >
                  <Trash2 :size="16" />
                </el-button>
              </el-tooltip>
            </div>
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
        @current-change="loadProducts"
      />
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Pencil, Plus, Save, Search, Trash2 } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import ProductImage from '@/components/ProductImage.vue'
import {
  deleteProduct,
  getAdminProducts,
  updateProductStatus,
  updateProductStock,
  type Product,
  type ProductStatus
} from '@/api/products'
import { getApiErrorMessage } from '@/utils/apiError'

const router = useRouter()
const products = ref<Product[]>([])
const keyword = ref('')
const statusFilter = ref<ProductStatus>()
const currentPage = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(false)
const stockDrafts = reactive<Record<number, number>>({})

const statusOptions: Array<{ label: string; value: ProductStatus }> = [
  { label: '草稿', value: 'DRAFT' },
  { label: '已上架', value: 'ON_SALE' },
  { label: '已下架', value: 'OFF_SALE' }
]

const formatPrice = (price: number) => Number(price).toFixed(2)

const loadProducts = async () => {
  loading.value = true
  try {
    const response = await getAdminProducts({
      page: currentPage.value,
      size: pageSize,
      keyword: keyword.value.trim() || undefined,
      status: statusFilter.value
    })
    products.value = response.data.data.records
    total.value = response.data.data.total
    products.value.forEach((product) => {
      stockDrafts[product.id] = product.stock
    })
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '后台商品列表加载失败'))
  } finally {
    loading.value = false
  }
}

const searchProducts = () => {
  currentPage.value = 1
  void loadProducts()
}

const resetFilters = () => {
  keyword.value = ''
  statusFilter.value = undefined
  currentPage.value = 1
  void loadProducts()
}

const handleStatusChange = async (product: Product, value: unknown) => {
  const status = value as ProductStatus
  if (!statusOptions.some((option) => option.value === status)) {
    return
  }

  try {
    const response = await updateProductStatus(product.id, status)
    Object.assign(product, response.data.data)
    ElMessage.success('商品状态已更新')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品状态更新失败'))
  }
}

const saveStock = async (product: Product) => {
  const stock = stockDrafts[product.id]
  if (!Number.isInteger(stock) || stock < 0) {
    ElMessage.warning('库存必须是大于等于 0 的整数')
    return
  }

  try {
    const response = await updateProductStock(product.id, stock)
    Object.assign(product, response.data.data)
    ElMessage.success('商品库存已更新')
  } catch (error) {
    stockDrafts[product.id] = product.stock
    ElMessage.error(getApiErrorMessage(error, '商品库存更新失败'))
  }
}

const removeProduct = async (product: Product) => {
  try {
    await ElMessageBox.confirm(
      `确定逻辑删除商品“${product.name}”吗？`,
      '删除商品',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await deleteProduct(product.id)
    ElMessage.success('商品已删除')

    if (products.value.length === 1 && currentPage.value > 1) {
      currentPage.value -= 1
    }
    await loadProducts()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(getApiErrorMessage(error, '商品删除失败'))
    }
  }
}

onMounted(() => {
  void loadProducts()
})
</script>

<style scoped>
.admin-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 24px;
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

.admin-heading :deep(.el-button > span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.admin-filters {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 180px auto auto;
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

.product-table-wrap {
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 0 0 7px 7px;
  background: #ffffff;
}

.table-product {
  display: flex;
  align-items: center;
  gap: 12px;
}

.table-product > div:last-child {
  min-width: 0;
}

.table-product strong,
.table-product span {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.table-product span {
  margin-top: 5px;
  color: #778092;
  font-size: 12px;
}

.stock-editor,
.row-actions {
  display: flex;
  align-items: center;
  gap: 7px;
}

.stock-editor :deep(.el-input-number) {
  width: 120px;
}

.row-actions .el-button {
  margin-left: 0;
}

.admin-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 22px;
}

@media (max-width: 760px) {
  .admin-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .admin-filters {
    grid-template-columns: 1fr;
  }

  .admin-filters .el-button,
  .admin-heading .el-button {
    width: 100%;
  }
}
</style>
