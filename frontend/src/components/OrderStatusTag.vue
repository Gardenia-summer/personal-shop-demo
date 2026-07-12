<template>
  <el-tag :type="getOrderStatusTagType(status)">
    {{ getOrderStatusLabel(status) }}
  </el-tag>
</template>

<script setup lang="ts">
import type { OrderStatus } from '@/api/orders'
import { getOrderStatusLabel, getOrderStatusTagType } from '@/utils/orderStatus'

defineProps<{
  status: OrderStatus
}>()
</script>
