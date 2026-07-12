<template>
  <AppLayout>
    <section class="catalog-heading">
      <div>
        <p class="section-label">商品目录</p>
        <h1>在售商品</h1>
      </div>
      <p>共 {{ total }} 件商品</p>
    </section>

    <section class="catalog-filters" aria-label="商品筛选">
      <el-input
        v-model="keyword"
        class="keyword-input"
        clearable
        placeholder="搜索商品名称或副标题"
        :prefix-icon="Search"
        @keyup.enter="searchProducts"
      />
      <el-select v-model="categoryId" clearable placeholder="全部分类">
        <el-option
          v-for="category in categories"
          :key="category.id"
          :label="category.name"
          :value="category.id"
        />
      </el-select>
      <el-button type="primary" @click="searchProducts">
        <Search :size="17" />
        搜索
      </el-button>
      <el-button @click="resetFilters">
        <RotateCcw :size="17" />
        重置
      </el-button>
    </section>

    <section v-loading="loading" class="catalog-results" aria-live="polite">
      <div v-if="products.length" class="product-grid">
        <RouterLink
          v-for="product in products"
          :key="product.id"
          class="product-card"
          :to="{ name: 'product-detail', params: { id: product.id } }"
        >
          <div class="product-card-media">
            <ProductImage :src="product.coverImage" :alt="product.name" />
          </div>
          <div class="product-card-body">
            <span class="product-category">{{ product.categoryName || '未分类' }}</span>
            <h2>{{ product.name }}</h2>
            <p>{{ product.subtitle || '暂无商品副标题' }}</p>
            <div class="product-card-footer">
              <strong>¥{{ formatPrice(product.price) }}</strong>
              <span>库存 {{ product.stock }}</span>
            </div>
          </div>
        </RouterLink>
      </div>

      <el-empty v-else-if="!loading" description="没有找到符合条件的商品" />
    </section>

    <div v-if="total > 0" class="catalog-pagination">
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
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { RotateCcw, Search } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import ProductImage from '@/components/ProductImage.vue'
import {
  getProductCategories,
  getProducts,
  type Product,
  type ProductCategory
} from '@/api/products'
import { getApiErrorMessage } from '@/utils/apiError'

const products = ref<Product[]>([])
const categories = ref<ProductCategory[]>([])
const keyword = ref('')
const categoryId = ref<number>()
const currentPage = ref(1)
const pageSize = 8
const total = ref(0)
const loading = ref(false)

const formatPrice = (price: number) => Number(price).toFixed(2)

const loadProducts = async () => {
  loading.value = true
  try {
    const response = await getProducts({
      page: currentPage.value,
      size: pageSize,
      keyword: keyword.value.trim() || undefined,
      categoryId: categoryId.value
    })
    products.value = response.data.data.records
    total.value = response.data.data.total
  } catch (error) {
    products.value = []
    total.value = 0
    ElMessage.error(getApiErrorMessage(error, '商品列表加载失败'))
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    const response = await getProductCategories()
    categories.value = response.data.data
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品分类加载失败'))
  }
}

const searchProducts = () => {
  currentPage.value = 1
  void loadProducts()
}

const resetFilters = () => {
  keyword.value = ''
  categoryId.value = undefined
  currentPage.value = 1
  void loadProducts()
}

onMounted(() => {
  void Promise.all([loadCategories(), loadProducts()])
})
</script>

<style scoped>
.catalog-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 24px;
}

.catalog-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.catalog-heading > p {
  margin: 0;
  color: #667185;
}

.catalog-filters {
  display: grid;
  grid-template-columns: minmax(240px, 1fr) 190px auto auto;
  gap: 10px;
  padding: 16px;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.catalog-filters .el-button {
  margin-left: 0;
}

.catalog-results {
  min-height: 320px;
  margin-top: 22px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.product-card {
  min-width: 0;
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  color: #172033;
  background: #ffffff;
  text-decoration: none;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.product-card:hover {
  border-color: #b8c0cc;
  box-shadow: 0 10px 24px rgba(29, 41, 57, 0.08);
}

.product-card-media {
  aspect-ratio: 4 / 3;
}

.product-card-body {
  padding: 16px;
}

.product-category {
  color: #a43b31;
  font-size: 12px;
  font-weight: 700;
}

.product-card h2 {
  margin: 8px 0 0;
  overflow: hidden;
  font-size: 17px;
  line-height: 1.4;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-card p {
  min-height: 42px;
  display: -webkit-box;
  margin: 7px 0 16px;
  overflow: hidden;
  color: #697386;
  font-size: 13px;
  line-height: 1.6;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.product-card-footer {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
}

.product-card-footer strong {
  color: #c33f33;
  font-size: 19px;
}

.product-card-footer span {
  color: #7a8494;
  font-size: 12px;
}

.catalog-pagination {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}

@media (max-width: 980px) {
  .product-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .catalog-filters {
    grid-template-columns: minmax(0, 1fr) 180px;
  }
}

@media (max-width: 560px) {
  .catalog-heading {
    align-items: flex-start;
    flex-direction: column;
    gap: 8px;
  }

  .catalog-filters,
  .product-grid {
    grid-template-columns: 1fr;
  }

  .catalog-filters .el-button {
    width: 100%;
  }
}
</style>
