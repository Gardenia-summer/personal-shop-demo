<template>
  <div class="order-detail-content">
    <section class="detail-section order-facts">
      <h2>订单信息</h2>
      <dl>
        <div>
          <dt>订单状态</dt>
          <dd><OrderStatusTag :status="order.status" /></dd>
        </div>
        <div>
          <dt>下单时间</dt>
          <dd>{{ formatDateTime(order.createdAt) }}</dd>
        </div>
        <div>
          <dt>支付单号</dt>
          <dd>{{ order.paymentNo }}</dd>
        </div>
        <div>
          <dt>支付状态</dt>
          <dd>{{ paymentStatusLabel }}</dd>
        </div>
        <div v-if="order.username">
          <dt>下单用户</dt>
          <dd>{{ order.username }}（ID {{ order.userId }}）</dd>
        </div>
        <div v-if="order.cancelledAt">
          <dt>取消时间</dt>
          <dd>{{ formatDateTime(order.cancelledAt) }}</dd>
        </div>
      </dl>
    </section>

    <section class="detail-section">
      <h2>收货信息</h2>
      <div class="receiver-line">
        <strong>{{ order.receiverName }}</strong>
        <span>{{ order.receiverPhone }}</span>
      </div>
      <p class="receiver-address">{{ order.receiverAddress }}</p>
    </section>

    <section
      v-if="order.shippingCompany || order.trackingNo || order.shippedAt"
      class="detail-section"
    >
      <h2>物流信息</h2>
      <dl class="shipping-facts">
        <div>
          <dt>物流公司</dt>
          <dd>{{ order.shippingCompany || '暂无' }}</dd>
        </div>
        <div>
          <dt>物流单号</dt>
          <dd>{{ order.trackingNo || '暂无' }}</dd>
        </div>
        <div>
          <dt>发货时间</dt>
          <dd>{{ order.shippedAt ? formatDateTime(order.shippedAt) : '暂无' }}</dd>
        </div>
      </dl>
    </section>

    <section class="detail-section">
      <h2>商品明细</h2>
      <div class="order-item-list">
        <article v-for="item in order.items" :key="item.id" class="order-item-row">
          <div class="item-image">
            <ProductImage :src="item.productImage" :alt="item.productName" />
          </div>
          <div class="item-main">
            <strong>{{ item.productName }}</strong>
            <span>商品编号 {{ item.productId }}</span>
          </div>
          <span>¥{{ formatPrice(item.unitPrice) }}</span>
          <span>× {{ item.quantity }}</span>
          <strong class="item-subtotal">¥{{ formatPrice(item.subtotal) }}</strong>
        </article>
      </div>
      <div class="order-total">
        <span>订单合计</span>
        <strong>¥{{ formatPrice(order.payAmount) }}</strong>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

import type { OrderDetail } from '@/api/orders'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import ProductImage from '@/components/ProductImage.vue'

const props = defineProps<{
  order: OrderDetail
}>()

const paymentStatusLabel = computed(() => {
  switch (props.order.paymentStatus) {
    case 'INIT':
      return '待支付'
    case 'SUCCESS':
      return '支付成功'
    case 'CLOSED':
      return '已关闭'
    case 'FAILED':
      return '支付失败'
    case 'TIMEOUT':
      return '支付超时'
    default:
      return '暂无支付记录'
  }
})

const formatPrice = (value: number) => Number(value).toFixed(2)

const formatDateTime = (value: string) => new Intl.DateTimeFormat('zh-CN', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hour12: false
}).format(new Date(value))
</script>

<style scoped>
.order-detail-content {
  border-top: 1px solid #dfe4eb;
}

.detail-section {
  padding: 26px 0;
  border-bottom: 1px solid #dfe4eb;
}

.detail-section h2 {
  margin: 0 0 18px;
  font-size: 19px;
}

.order-facts dl {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px 28px;
  margin: 0;
}

.order-facts dt {
  color: #748092;
  font-size: 13px;
}

.order-facts dd {
  min-width: 0;
  margin: 7px 0 0;
  overflow-wrap: anywhere;
  font-weight: 650;
}

.receiver-line {
  display: flex;
  align-items: center;
  gap: 16px;
}

.receiver-line span,
.receiver-address {
  color: #5f6b7d;
}

.shipping-facts {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px 28px;
  margin: 0;
}

.shipping-facts dt {
  color: #748092;
  font-size: 13px;
}

.shipping-facts dd {
  margin: 7px 0 0;
  overflow-wrap: anywhere;
  font-weight: 650;
}

.receiver-address {
  margin: 10px 0 0;
  line-height: 1.7;
}

.order-item-list {
  border: 1px solid #dfe4eb;
  border-radius: 7px;
  background: #ffffff;
}

.order-item-row {
  min-height: 92px;
  display: grid;
  grid-template-columns: 64px minmax(220px, 1fr) 110px 70px 120px;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
}

.order-item-row + .order-item-row {
  border-top: 1px solid #e4e8ee;
}

.item-image {
  width: 64px;
  height: 64px;
  overflow: hidden;
  border-radius: 6px;
}

.item-main {
  min-width: 0;
}

.item-main strong,
.item-main span {
  display: block;
}

.item-main strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-main span {
  margin-top: 7px;
  color: #778092;
  font-size: 12px;
}

.item-subtotal,
.order-total strong {
  color: #c33f33;
}

.order-total {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 24px;
  margin-top: 18px;
}

.order-total span {
  color: #657084;
}

.order-total strong {
  font-size: 24px;
}

@media (max-width: 800px) {
  .order-facts dl {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .shipping-facts {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .order-item-row {
    grid-template-columns: 64px minmax(0, 1fr) auto;
  }

  .order-item-row > span {
    grid-column: 2;
  }

  .item-subtotal {
    grid-column: 3;
    grid-row: 1 / span 3;
  }
}

@media (max-width: 520px) {
  .order-facts dl {
    grid-template-columns: 1fr;
  }

  .shipping-facts {
    grid-template-columns: 1fr;
  }

  .order-item-row {
    grid-template-columns: 54px minmax(0, 1fr);
    gap: 10px;
  }

  .item-image {
    width: 54px;
    height: 54px;
  }

  .item-subtotal {
    grid-column: 2;
    grid-row: auto;
  }

  .order-total {
    justify-content: space-between;
  }
}
</style>
