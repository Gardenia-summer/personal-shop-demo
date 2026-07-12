<template>
  <div class="app-shell">
    <header class="topbar">
      <div class="topbar-inner">
        <RouterLink class="topbar-brand" to="/products">
          <Store :size="22" aria-hidden="true" />
          <span>Personal Shop</span>
        </RouterLink>

        <nav class="main-nav" aria-label="主导航">
          <RouterLink to="/products">商品</RouterLink>
          <RouterLink v-if="userStore.isLoggedIn" to="/cart">
            购物车<span v-if="cartStore.totalQuantity" class="cart-count">{{ cartStore.totalQuantity }}</span>
          </RouterLink>
          <RouterLink v-if="userStore.isLoggedIn" to="/profile/addresses">地址</RouterLink>
          <RouterLink v-if="userStore.isLoggedIn" to="/orders">订单</RouterLink>
          <RouterLink v-if="userStore.isLoggedIn" to="/">账户</RouterLink>
          <RouterLink v-if="userStore.isAdmin" to="/admin/products">商品管理</RouterLink>
          <RouterLink v-if="userStore.isAdmin" to="/admin/orders">订单管理</RouterLink>
        </nav>

        <div class="topbar-actions">
          <template v-if="userStore.isLoggedIn">
            <span class="user-summary">
              {{ userStore.user?.username }} · {{ userStore.user?.role }}
            </span>
            <el-tooltip content="退出登录" placement="bottom">
              <el-button circle aria-label="退出登录" @click="logout">
                <LogOut :size="18" aria-hidden="true" />
              </el-button>
            </el-tooltip>
          </template>
          <template v-else>
            <el-button text @click="router.push('/login')">登录</el-button>
            <el-button type="primary" @click="router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main :class="contentClass">
      <slot />
    </main>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { LogOut, Store } from '@lucide/vue'

import { useUserStore } from '@/stores/user'
import { useCartStore } from '@/stores/cart'

withDefaults(defineProps<{
  contentClass?: string
}>(), {
  contentClass: 'page-content'
})

const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()

const logout = async () => {
  userStore.clearAuth()
  cartStore.resetCart()
  ElMessage.success('已退出登录')
  await router.replace({ name: 'login' })
}

onMounted(() => {
  if (userStore.isLoggedIn) {
    void cartStore.ensureLoaded().catch(() => undefined)
  }
})
</script>

<style scoped>
.topbar-inner {
  min-height: 64px;
  display: grid;
  grid-template-columns: auto 1fr auto;
}

.topbar-brand {
  justify-self: start;
}

.main-nav {
  display: flex;
  justify-content: center;
  align-items: stretch;
  gap: 6px;
  height: 64px;
}

.main-nav a {
  position: relative;
  display: flex;
  align-items: center;
  padding: 0 13px;
  color: #586376;
  font-size: 14px;
  text-decoration: none;
}

.main-nav a.router-link-active {
  color: #172033;
  font-weight: 700;
}

.main-nav a.router-link-active::after {
  content: '';
  position: absolute;
  right: 13px;
  bottom: 0;
  left: 13px;
  height: 2px;
  background: #d14d3f;
}

.cart-count {
  min-width: 18px;
  height: 18px;
  display: inline-grid;
  place-items: center;
  margin-left: 5px;
  padding: 0 5px;
  border-radius: 9px;
  color: #ffffff;
  background: #c33f33;
  font-size: 11px;
  line-height: 1;
}

.page-content {
  width: min(100% - 32px, 1180px);
  margin: 0 auto;
  padding: 38px 0 64px;
}

@media (max-width: 760px) {
  .topbar-inner {
    grid-template-columns: 1fr auto;
    padding: 10px 0;
  }

  .main-nav {
    grid-column: 1 / -1;
    grid-row: 2;
    justify-content: flex-start;
    height: 42px;
    overflow-x: auto;
  }

  .main-nav a {
    flex: 0 0 auto;
    padding: 0 10px;
  }

  .topbar-actions {
    justify-self: end;
  }
}
</style>
