<template>
  <AppLayout content-class="dashboard">
    <section class="page-heading">
      <p class="section-label">账户中心</p>
      <h1>你好，{{ userStore.user?.username }}</h1>
      <p>当前登录鉴权和商品模块均已启用。</p>
    </section>

    <section class="summary-grid" aria-label="账户摘要">
      <article class="summary-card">
        <span class="summary-icon"><UserRound :size="20" /></span>
        <div>
          <p>用户 ID</p>
          <strong>{{ userStore.user?.id }}</strong>
        </div>
      </article>
      <article class="summary-card">
        <span class="summary-icon"><ShieldCheck :size="20" /></span>
        <div>
          <p>当前角色</p>
          <strong>{{ userStore.user?.role }}</strong>
        </div>
      </article>
      <article class="summary-card">
        <span class="summary-icon"><KeyRound :size="20" /></span>
        <div>
          <p>认证方式</p>
          <strong>JWT Bearer</strong>
        </div>
      </article>
    </section>

    <section class="verification-section">
      <div class="section-heading-row">
        <div>
          <h2>接口验证</h2>
          <p>检查当前 token 对普通接口和管理员接口的访问结果。</p>
        </div>
      </div>

      <div class="verification-list">
        <div class="verification-row">
          <div>
            <strong>后端健康检查</strong>
            <code>GET /api/health</code>
          </div>
          <el-button :loading="healthLoading" @click="checkHealth">
            <RefreshCw v-if="!healthLoading" :size="17" />
            验证
          </el-button>
        </div>
        <div class="verification-row">
          <div>
            <strong>管理员权限检查</strong>
            <code>GET /api/admin/health</code>
          </div>
          <el-button type="primary" :loading="adminLoading" @click="checkAdmin">
            <ShieldCheck v-if="!adminLoading" :size="17" />
            验证 ADMIN
          </el-button>
        </div>
      </div>

      <el-alert
        v-if="resultMessage"
        class="verification-result"
        :title="resultMessage"
        :type="resultType"
        :closable="false"
        show-icon
      />
    </section>
  </AppLayout>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { KeyRound, RefreshCw, ShieldCheck, UserRound } from '@lucide/vue'

import AppLayout from '@/components/AppLayout.vue'
import { getAdminHealth } from '@/api/admin'
import { getHealth } from '@/api/health'
import { useUserStore } from '@/stores/user'
import { getApiErrorMessage } from '@/utils/apiError'

const userStore = useUserStore()
const healthLoading = ref(false)
const adminLoading = ref(false)
const resultMessage = ref('')
const resultType = ref<'success' | 'error'>('success')

const checkHealth = async () => {
  healthLoading.value = true
  try {
    const response = await getHealth()
    resultType.value = 'success'
    resultMessage.value = `后端状态：${response.data.data.status}`
  } catch (error) {
    resultType.value = 'error'
    resultMessage.value = getApiErrorMessage(error, '健康检查失败')
  } finally {
    healthLoading.value = false
  }
}

const checkAdmin = async () => {
  adminLoading.value = true
  try {
    const response = await getAdminHealth()
    resultType.value = 'success'
    resultMessage.value = `ADMIN 验证通过：${response.data.data.username}`
  } catch (error) {
    resultType.value = 'error'
    resultMessage.value = getApiErrorMessage(error, '管理员权限验证失败')
  } finally {
    adminLoading.value = false
  }
}
</script>
