<template>
  <AppLayout>
    <section class="cart-heading">
      <div>
        <p class="section-label">购物车</p>
        <h1>已选商品</h1>
        <p>共 {{ cartStore.totalQuantity }} 件商品</p>
      </div>
      <el-button
        v-if="cartStore.items.length"
        plain
        type="danger"
        @click="clearCart"
      >
        <Trash2 :size="17" />
        清空购物车
      </el-button>
    </section>

    <section v-loading="cartStore.loading" class="cart-content">
      <div v-if="cartStore.items.length" class="cart-list">
        <article
          v-for="item in cartStore.items"
          :key="item.id"
          class="cart-row"
          :class="{ unavailable: !item.available }"
        >
          <el-checkbox
            :model-value="item.selected"
            :disabled="!item.available || busyIds.has(item.id)"
            aria-label="选择商品"
            @change="updateSelected(item, $event)"
          />

          <RouterLink class="cart-product" :to="`/products/${item.productId}`">
            <div class="cart-image">
              <ProductImage :src="item.productImage" :alt="item.productName" />
            </div>
            <div>
              <strong>{{ item.productName }}</strong>
              <span v-if="item.available">库存 {{ item.stock }}</span>
              <el-tag v-else size="small" type="info">商品不可用</el-tag>
            </div>
          </RouterLink>

          <span class="unit-price">¥{{ formatPrice(item.unitPrice) }}</span>

          <el-input-number
            :model-value="item.quantity"
            :min="1"
            :max="Math.max(1, item.stock)"
            :disabled="!item.available || busyIds.has(item.id)"
            controls-position="right"
            @change="updateQuantity(item, $event)"
          />

          <strong class="subtotal">¥{{ formatPrice(item.subtotal) }}</strong>

          <el-tooltip content="删除商品" placement="top">
            <el-button
              circle
              plain
              type="danger"
              :loading="busyIds.has(item.id)"
              aria-label="删除商品"
              @click="removeItem(item)"
            >
              <Trash2 v-if="!busyIds.has(item.id)" :size="16" />
            </el-button>
          </el-tooltip>
        </article>
      </div>

      <el-empty v-else-if="!cartStore.loading" description="购物车还是空的">
        <el-button type="primary" @click="router.push('/products')">去挑选商品</el-button>
      </el-empty>
    </section>

    <section v-if="cartStore.items.length" class="cart-summary">
      <div>
        <span>已选 {{ cartStore.selectedQuantity }} 件</span>
        <strong>合计：¥{{ formatPrice(cartStore.selectedAmount) }}</strong>
      </div>
      <el-button
        type="primary"
        size="large"
        :disabled="cartStore.selectedQuantity === 0"
        @click="router.push('/checkout')"
      >
        去结算
        <ArrowRight :size="18" />
      </el-button>
    </section>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowRight, Trash2 } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import ProductImage from '@/components/ProductImage.vue'
import type { CartItem } from '@/api/cart'
import { useCartStore } from '@/stores/cart'
import { getApiErrorMessage } from '@/utils/apiError'

const router = useRouter()
const cartStore = useCartStore()
const busyIds = ref(new Set<number>())

const formatPrice = (value: number) => Number(value).toFixed(2)

const withBusyItem = async (id: number, action: () => Promise<void>) => {
  busyIds.value.add(id)
  try {
    await action()
  } finally {
    busyIds.value.delete(id)
  }
}

const updateSelected = async (item: CartItem, value: unknown) => {
  try {
    await withBusyItem(item.id, () =>
      cartStore.updateItem(item.id, { selected: Boolean(value) })
    )
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '选中状态更新失败'))
  }
}

const updateQuantity = async (item: CartItem, value: unknown) => {
  const quantity = Number(value)
  if (!Number.isInteger(quantity) || quantity < 1) {
    return
  }
  try {
    await withBusyItem(item.id, () => cartStore.updateItem(item.id, { quantity }))
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品数量更新失败'))
  }
}

const removeItem = async (item: CartItem) => {
  try {
    await withBusyItem(item.id, () => cartStore.removeItem(item.id))
    ElMessage.success('商品已从购物车删除')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '购物车商品删除失败'))
  }
}

const clearCart = async () => {
  try {
    await ElMessageBox.confirm('确定清空当前购物车吗？', '清空购物车', {
      type: 'warning',
      confirmButtonText: '清空',
      cancelButtonText: '取消'
    })
    await cartStore.clearCart()
    ElMessage.success('购物车已清空')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(getApiErrorMessage(error, '购物车清空失败'))
    }
  }
}

onMounted(() => {
  void cartStore.loadCart().catch((error) => {
    ElMessage.error(getApiErrorMessage(error, '购物车加载失败'))
  })
})
</script>

<style scoped>
.cart-heading {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.cart-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.cart-heading p:last-child {
  margin: 8px 0 0;
  color: #697386;
}

.cart-heading :deep(.el-button > span),
.cart-summary :deep(.el-button > span) {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.cart-content {
  min-height: 300px;
}

.cart-list {
  overflow: hidden;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.cart-row {
  min-height: 112px;
  display: grid;
  grid-template-columns: 28px minmax(260px, 1fr) 110px 150px 120px 42px;
  align-items: center;
  gap: 16px;
  padding: 16px 18px;
}

.cart-row + .cart-row {
  border-top: 1px solid #e3e7ed;
}

.cart-row.unavailable {
  background: #f8f9fb;
}

.cart-product {
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 14px;
  color: #172033;
  text-decoration: none;
}

.cart-image {
  width: 76px;
  height: 76px;
  flex: 0 0 76px;
  overflow: hidden;
  border-radius: 6px;
}

.cart-product strong,
.cart-product span {
  display: block;
}

.cart-product strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cart-product span {
  margin-top: 7px;
  color: #778092;
  font-size: 12px;
}

.cart-row :deep(.el-input-number) {
  width: 140px;
}

.unit-price {
  color: #596476;
}

.subtotal {
  color: #c33f33;
  font-size: 16px;
}

.cart-summary {
  min-height: 82px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 28px;
  margin-top: 18px;
  padding: 14px 18px;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.cart-summary > div {
  text-align: right;
}

.cart-summary span,
.cart-summary strong {
  display: block;
}

.cart-summary span {
  color: #697386;
  font-size: 13px;
}

.cart-summary strong {
  margin-top: 4px;
  color: #c33f33;
  font-size: 20px;
}

@media (max-width: 900px) {
  .cart-row {
    grid-template-columns: 28px minmax(0, 1fr) 42px;
  }

  .unit-price,
  .subtotal,
  .cart-row :deep(.el-input-number) {
    grid-column: 2;
  }
}

@media (max-width: 560px) {
  .cart-heading,
  .cart-summary {
    align-items: stretch;
    flex-direction: column;
  }

  .cart-heading .el-button,
  .cart-summary .el-button {
    width: 100%;
  }

  .cart-summary > div {
    text-align: left;
  }

  .cart-row {
    gap: 12px;
    padding: 14px;
  }

  .cart-image {
    width: 62px;
    height: 62px;
    flex-basis: 62px;
  }
}
</style>
