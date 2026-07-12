<template>
  <AppLayout>
    <el-button class="back-button" text @click="router.push('/products')">
      <ArrowLeft :size="18" />
      返回商品列表
    </el-button>

    <div v-loading="loading" class="detail-state">
      <el-result
        v-if="notFound"
        icon="warning"
        title="商品不可用"
        sub-title="该商品不存在、已下架或尚未上架"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/products')">浏览其他商品</el-button>
        </template>
      </el-result>

      <template v-else-if="product">
        <section class="product-detail">
          <div class="detail-media">
            <ProductImage :src="product.coverImage" :alt="product.name" />
          </div>

          <div class="detail-info">
            <span class="product-category">{{ product.categoryName || '未分类' }}</span>
            <h1>{{ product.name }}</h1>
            <p class="product-subtitle">{{ product.subtitle || '暂无商品副标题' }}</p>

            <strong class="product-price">¥{{ formatPrice(product.price) }}</strong>

            <div class="purchase-actions">
              <el-input-number
                v-model="quantity"
                :min="1"
                :max="Math.max(product.stock, 1)"
                :disabled="product.stock <= 0 || adding"
                aria-label="购买数量"
              />
              <el-button
                type="primary"
                :loading="adding"
                :disabled="product.stock <= 0"
                @click="addToCart"
              >
                <ShoppingCart :size="18" aria-hidden="true" />
                {{ product.stock > 0 ? '加入购物车' : '暂时缺货' }}
              </el-button>
            </div>

            <dl class="product-facts">
              <div>
                <dt>库存</dt>
                <dd>{{ product.stock }}</dd>
              </div>
              <div>
                <dt>销售状态</dt>
                <dd>
                  <el-tag :type="product.stock > 0 ? 'success' : 'info'">
                    {{ product.stock > 0 ? '有货' : '暂时缺货' }}
                  </el-tag>
                </dd>
              </div>
              <div>
                <dt>商品编号</dt>
                <dd>{{ product.id }}</dd>
              </div>
            </dl>
          </div>
        </section>

        <section class="product-description">
          <h2>商品详情</h2>
          <p>{{ product.description || '暂无商品详情' }}</p>
        </section>
      </template>
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, ShoppingCart } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import ProductImage from '@/components/ProductImage.vue'
import { getProduct, type Product } from '@/api/products'
import { useCartStore } from '@/stores/cart'
import { useUserStore } from '@/stores/user'
import { getApiErrorMessage, getApiErrorStatus } from '@/utils/apiError'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()
const userStore = useUserStore()
const product = ref<Product | null>(null)
const loading = ref(false)
const notFound = ref(false)
const adding = ref(false)
const quantity = ref(1)

const formatPrice = (price: number) => Number(price).toFixed(2)

const loadProduct = async () => {
  const id = Number(route.params.id)
  if (!Number.isSafeInteger(id) || id <= 0) {
    notFound.value = true
    return
  }

  loading.value = true
  try {
    const response = await getProduct(id)
    product.value = response.data.data
  } catch (error) {
    if (getApiErrorStatus(error) === 404) {
      notFound.value = true
    } else {
      ElMessage.error(getApiErrorMessage(error, '商品详情加载失败'))
    }
  } finally {
    loading.value = false
  }
}

const addToCart = async () => {
  if (!product.value || product.value.stock <= 0) {
    return
  }

  if (!userStore.isLoggedIn) {
    await router.push({
      name: 'login',
      query: { redirect: route.fullPath }
    })
    return
  }

  adding.value = true
  try {
    await cartStore.addProduct(product.value.id, quantity.value)
    ElMessage.success(`已将 ${quantity.value} 件商品加入购物车`)
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '加入购物车失败'))
  } finally {
    adding.value = false
  }
}

onMounted(() => {
  void loadProduct()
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
  min-height: 420px;
}

.product-detail {
  display: grid;
  grid-template-columns: minmax(320px, 1fr) minmax(320px, 1fr);
  gap: 44px;
  align-items: start;
}

.detail-media {
  aspect-ratio: 4 / 3;
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
}

.detail-info {
  padding-top: 10px;
}

.product-category {
  color: #a43b31;
  font-size: 13px;
  font-weight: 700;
}

.detail-info h1 {
  margin: 10px 0 0;
  font-size: 30px;
  line-height: 1.3;
  letter-spacing: 0;
}

.product-subtitle {
  margin: 12px 0 26px;
  color: #697386;
  font-size: 16px;
  line-height: 1.7;
}

.product-price {
  display: block;
  color: #c33f33;
  font-size: 28px;
}

.purchase-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 22px;
}

.purchase-actions .el-button {
  min-width: 150px;
}

.purchase-actions .el-button :deep(span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.product-facts {
  margin: 30px 0 0;
  border-top: 1px solid #dfe4eb;
}

.product-facts > div {
  min-height: 54px;
  display: grid;
  grid-template-columns: 110px 1fr;
  align-items: center;
  border-bottom: 1px solid #e3e7ed;
}

.product-facts dt {
  color: #6b7587;
}

.product-facts dd {
  margin: 0;
  font-weight: 650;
}

.product-description {
  margin-top: 42px;
  padding-top: 28px;
  border-top: 1px solid #d9dee7;
}

.product-description h2 {
  margin: 0;
  font-size: 20px;
}

.product-description p {
  margin: 14px 0 0;
  color: #4e596b;
  line-height: 1.9;
  white-space: pre-wrap;
}

@media (max-width: 760px) {
  .product-detail {
    grid-template-columns: 1fr;
    gap: 24px;
  }

  .detail-info h1 {
    font-size: 25px;
  }

  .purchase-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .purchase-actions :deep(.el-input-number),
  .purchase-actions .el-button {
    width: 100%;
  }
}
</style>
