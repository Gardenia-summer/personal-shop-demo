<template>
  <AppLayout>
    <section class="checkout-heading">
      <p class="section-label">结算</p>
      <h1>确认配送信息</h1>
    </section>

    <div v-loading="loading" class="checkout-state">
      <el-result
        v-if="!loading && cartStore.selectedItems.length === 0"
        icon="info"
        title="没有选中的商品"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/cart')">返回购物车</el-button>
        </template>
      </el-result>

      <div v-else class="checkout-grid">
        <section class="checkout-section">
          <div class="section-heading-row">
            <div>
              <h2>选择收货地址</h2>
              <p>订单将配送到选中的地址。</p>
            </div>
            <el-button text type="primary" @click="router.push('/profile/addresses')">
              管理地址
            </el-button>
          </div>

          <el-radio-group v-if="addresses.length" v-model="selectedAddressId" class="address-options">
            <label
              v-for="address in addresses"
              :key="address.id"
              class="address-option"
              :class="{ selected: selectedAddressId === address.id }"
            >
              <el-radio :value="address.id">
                <span class="address-name">{{ address.receiverName }}</span>
              </el-radio>
              <span>{{ address.receiverPhone }}</span>
              <p>
                {{ address.province }}{{ address.city }}{{ address.district }}
                {{ address.detailAddress }}
              </p>
              <el-tag v-if="address.isDefault" size="small" type="success">默认</el-tag>
            </label>
          </el-radio-group>

          <el-empty v-else description="请先添加收货地址">
            <el-button type="primary" @click="router.push('/profile/addresses')">新增地址</el-button>
          </el-empty>
        </section>

        <aside class="checkout-summary">
          <h2>商品清单</h2>
          <div class="checkout-items">
            <div v-for="item in cartStore.selectedItems" :key="item.id" class="checkout-item">
              <div class="checkout-image">
                <ProductImage :src="item.productImage" :alt="item.productName" />
              </div>
              <div>
                <strong>{{ item.productName }}</strong>
                <span>数量 {{ item.quantity }}</span>
              </div>
              <strong>¥{{ formatPrice(item.subtotal) }}</strong>
            </div>
          </div>
          <div class="checkout-total">
            <span>共 {{ cartStore.selectedQuantity }} 件</span>
            <strong>¥{{ formatPrice(cartStore.selectedAmount) }}</strong>
          </div>
          <el-button
            class="submit-order-button"
            type="primary"
            size="large"
            :loading="submitting"
            :disabled="!selectedAddressId || cartStore.selectedItems.length === 0"
            @click="submitOrder"
          >
            提交订单
          </el-button>
        </aside>
      </div>
    </div>
  </AppLayout>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import AppLayout from '@/components/AppLayout.vue'
import ProductImage from '@/components/ProductImage.vue'
import { getAddresses, type Address } from '@/api/addresses'
import { createOrder } from '@/api/orders'
import { useCartStore } from '@/stores/cart'
import { getApiErrorMessage } from '@/utils/apiError'

const router = useRouter()
const cartStore = useCartStore()
const addresses = ref<Address[]>([])
const selectedAddressId = ref<number>()
const loading = ref(false)
const submitting = ref(false)

const formatPrice = (value: number) => Number(value).toFixed(2)

const loadCheckout = async () => {
  loading.value = true
  try {
    const [, addressResponse] = await Promise.all([
      cartStore.loadCart(),
      getAddresses()
    ])
    addresses.value = addressResponse.data.data
    selectedAddressId.value = addresses.value.find((address) => address.isDefault)?.id
      ?? addresses.value[0]?.id
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '结算信息加载失败'))
  } finally {
    loading.value = false
  }
}

const submitOrder = async () => {
  const addressId = selectedAddressId.value
  if (!addressId) {
    ElMessage.warning('请选择收货地址')
    return
  }
  if (cartStore.selectedItems.length === 0) {
    ElMessage.warning('请选择需要结算的商品')
    return
  }

  submitting.value = true
  try {
    const response = await createOrder({
      addressId,
      items: cartStore.selectedItems.map((item) => ({
        productId: item.productId,
        quantity: item.quantity
      }))
    })
    const created = response.data.data
    await cartStore.loadCart()
    await router.replace({
      name: 'mock-pay',
      query: {
        orderNo: created.orderNo,
        paymentNo: created.paymentNo
      }
    })
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '订单创建失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void loadCheckout()
})
</script>

<style scoped>
.checkout-heading {
  margin-bottom: 22px;
}

.checkout-heading h1 {
  margin: 0;
  font-size: 28px;
  letter-spacing: 0;
}

.checkout-state {
  min-height: 380px;
}

.checkout-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 380px;
  gap: 20px;
  align-items: start;
}

.checkout-section,
.checkout-summary {
  padding: 22px;
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.section-heading-row {
  display: flex;
  align-items: start;
  justify-content: space-between;
  gap: 16px;
}

.section-heading-row h2,
.checkout-summary h2 {
  margin: 0;
  font-size: 19px;
}

.section-heading-row p {
  margin: 7px 0 0;
  color: #697386;
}

.address-options {
  width: 100%;
  display: grid;
  gap: 10px;
  margin-top: 20px;
}

.address-option {
  position: relative;
  display: block;
  padding: 16px;
  border: 1px solid #dfe4eb;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
}

.address-option.selected {
  border-color: #409eff;
  box-shadow: 0 0 0 1px #409eff;
}

.address-option > span {
  margin-left: 10px;
  color: #657084;
}

.address-option p {
  margin: 10px 0 0 26px;
  color: #4d596b;
  line-height: 1.6;
}

.address-option > .el-tag {
  position: absolute;
  top: 14px;
  right: 14px;
}

.address-name {
  font-weight: 700;
}

.checkout-items {
  margin-top: 18px;
}

.checkout-item {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  padding: 12px 0;
}

.checkout-item + .checkout-item {
  border-top: 1px solid #e5e8ed;
}

.checkout-image {
  width: 52px;
  height: 52px;
  overflow: hidden;
  border-radius: 6px;
}

.checkout-item strong,
.checkout-item span {
  display: block;
}

.checkout-item span {
  margin-top: 5px;
  color: #748092;
  font-size: 12px;
}

.checkout-item > strong {
  color: #c33f33;
}

.checkout-total {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 16px;
  border-top: 1px solid #dfe4eb;
}

.checkout-total span {
  color: #697386;
}

.checkout-total strong {
  color: #c33f33;
  font-size: 22px;
}

.submit-order-button {
  width: 100%;
  margin-top: 20px;
}

@media (max-width: 900px) {
  .checkout-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .checkout-section,
  .checkout-summary {
    padding: 17px;
  }

  .section-heading-row {
    align-items: stretch;
    flex-direction: column;
  }

  .address-option > span {
    display: block;
    margin: 8px 0 0 26px;
  }
}
</style>
