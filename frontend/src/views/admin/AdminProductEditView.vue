<template>
  <AppLayout>
    <el-button class="back-button" text @click="router.push('/admin/products')">
      <ArrowLeft :size="18" />
      返回商品管理
    </el-button>

    <div v-loading="loading" class="edit-state">
      <el-result
        v-if="notFound"
        icon="warning"
        title="商品不存在"
        sub-title="该商品可能已经被删除"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/admin/products')">返回商品管理</el-button>
        </template>
      </el-result>

      <template v-else-if="product">
        <section class="form-page-heading">
          <div>
            <p class="section-label">后台管理</p>
            <h1>编辑商品</h1>
            <p>{{ product.name }}</p>
          </div>
          <el-tag :type="statusTagType(product.status)">
            {{ statusLabel(product.status) }}
          </el-tag>
        </section>

        <ProductForm
          mode="edit"
          :categories="categories"
          :initial-product="product"
          :submitting="submitting"
          @update="submit"
          @cancel="router.push('/admin/products')"
        />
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
import ProductForm from '@/components/ProductForm.vue'
import {
  getAdminProduct,
  getProductCategories,
  updateProduct,
  type Product,
  type ProductCategory,
  type ProductStatus,
  type ProductUpdateRequest
} from '@/api/products'
import { getApiErrorMessage, getApiErrorStatus } from '@/utils/apiError'

const route = useRoute()
const router = useRouter()
const product = ref<Product | null>(null)
const categories = ref<ProductCategory[]>([])
const loading = ref(false)
const submitting = ref(false)
const notFound = ref(false)

const statusLabel = (status: ProductStatus) => ({
  DRAFT: '草稿',
  ON_SALE: '已上架',
  OFF_SALE: '已下架'
}[status])

const statusTagType = (status: ProductStatus) => {
  if (status === 'ON_SALE') return 'success'
  if (status === 'DRAFT') return 'warning'
  return 'info'
}

const loadData = async () => {
  const id = Number(route.params.id)
  if (!Number.isSafeInteger(id) || id <= 0) {
    notFound.value = true
    return
  }

  loading.value = true
  try {
    const [productResponse, categoryResponse] = await Promise.all([
      getAdminProduct(id),
      getProductCategories()
    ])
    product.value = productResponse.data.data
    categories.value = categoryResponse.data.data
  } catch (error) {
    if (getApiErrorStatus(error) === 404) {
      notFound.value = true
    } else {
      ElMessage.error(getApiErrorMessage(error, '商品信息加载失败'))
    }
  } finally {
    loading.value = false
  }
}

const submit = async (payload: ProductUpdateRequest) => {
  if (!product.value) {
    return
  }

  submitting.value = true
  try {
    await updateProduct(product.value.id, payload)
    ElMessage.success('商品信息已更新')
    await router.push('/admin/products')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品信息更新失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void loadData()
})
</script>

<style scoped>
.back-button {
  margin: -6px 0 18px;
}

.back-button :deep(span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.edit-state {
  min-height: 420px;
}

.form-page-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.form-page-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.form-page-heading p:last-child {
  margin: 9px 0 0;
  color: #697386;
}
</style>
