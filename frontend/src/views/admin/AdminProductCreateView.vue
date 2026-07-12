<template>
  <AppLayout>
    <el-button class="back-button" text @click="router.push('/admin/products')">
      <ArrowLeft :size="18" />
      返回商品管理
    </el-button>

    <section class="form-page-heading">
      <p class="section-label">后台管理</p>
      <h1>新增商品</h1>
      <p>新商品创建后默认为草稿状态。</p>
    </section>

    <ProductForm
      mode="create"
      :categories="categories"
      :submitting="submitting"
      @create="submit"
      @cancel="router.push('/admin/products')"
    />
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import ProductForm from '@/components/ProductForm.vue'
import {
  createProduct,
  getProductCategories,
  type ProductCategory,
  type ProductCreateRequest
} from '@/api/products'
import { getApiErrorMessage } from '@/utils/apiError'

const router = useRouter()
const categories = ref<ProductCategory[]>([])
const submitting = ref(false)

const loadCategories = async () => {
  try {
    const response = await getProductCategories()
    categories.value = response.data.data
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品分类加载失败'))
  }
}

const submit = async (payload: ProductCreateRequest) => {
  submitting.value = true
  try {
    await createProduct(payload)
    ElMessage.success('商品创建成功')
    await router.push('/admin/products')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品创建失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void loadCategories()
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

.form-page-heading {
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
