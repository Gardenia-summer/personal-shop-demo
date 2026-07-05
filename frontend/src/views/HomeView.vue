<template>
  <main class="home-page">
    <section class="welcome-panel">
      <p class="eyebrow">Personal Shop Demo</p>
      <h1>个人自营商城 Demo</h1>
      <p class="description">
        当前是项目第一轮骨架，后续会逐步补齐商品、购物车、订单、MockPay 和后台管理。
      </p>
      <el-button type="primary" @click="checkHealth">检查后端健康状态</el-button>
      <p v-if="healthMessage" class="health-message">{{ healthMessage }}</p>
    </section>
  </main>
</template>

<script setup lang="ts">
import { ref } from 'vue'

import { getHealth } from '@/api/health'

const healthMessage = ref('')

const checkHealth = async () => {
  const response = await getHealth()
  healthMessage.value = response.data.message
}
</script>
