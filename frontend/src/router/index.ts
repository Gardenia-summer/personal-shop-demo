import { createRouter, createWebHistory } from 'vue-router'

import { pinia } from '@/stores'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'home',
      component: () => import('@/views/HomeView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/products',
      name: 'products',
      component: () => import('@/views/ProductListView.vue')
    },
    {
      path: '/products/:id',
      name: 'product-detail',
      component: () => import('@/views/ProductDetailView.vue')
    },
    {
      path: '/cart',
      name: 'cart',
      component: () => import('@/views/CartView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/profile/addresses',
      name: 'addresses',
      component: () => import('@/views/AddressView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/checkout',
      name: 'checkout',
      component: () => import('@/views/CheckoutView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/orders',
      name: 'orders',
      component: () => import('@/views/OrderListView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/orders/:orderNo',
      name: 'order-detail',
      component: () => import('@/views/OrderDetailView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/mock-pay',
      name: 'mock-pay',
      component: () => import('@/views/MockPayView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/payment-result',
      name: 'payment-result',
      component: () => import('@/views/PaymentResultView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/admin/products',
      name: 'admin-products',
      component: () => import('@/views/admin/AdminProductListView.vue'),
      meta: { requiresAdmin: true }
    },
    {
      path: '/admin/products/create',
      name: 'admin-product-create',
      component: () => import('@/views/admin/AdminProductCreateView.vue'),
      meta: { requiresAdmin: true }
    },
    {
      path: '/admin/products/:id/edit',
      name: 'admin-product-edit',
      component: () => import('@/views/admin/AdminProductEditView.vue'),
      meta: { requiresAdmin: true }
    },
    {
      path: '/admin/orders',
      name: 'admin-orders',
      component: () => import('@/views/admin/AdminOrderListView.vue'),
      meta: { requiresAdmin: true }
    },
    {
      path: '/admin/orders/:orderNo',
      name: 'admin-order-detail',
      component: () => import('@/views/admin/AdminOrderDetailView.vue'),
      meta: { requiresAdmin: true }
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { guestOnly: true }
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/RegisterView.vue'),
      meta: { guestOnly: true }
    }
  ]
})

router.beforeEach(async (to) => {
  const userStore = useUserStore(pinia)
  await userStore.initialize()

  if ((to.meta.requiresAuth || to.meta.requiresAdmin) && !userStore.isLoggedIn) {
    return {
      name: 'login',
      query: { redirect: to.fullPath }
    }
  }

  if (to.meta.requiresAdmin && !userStore.isAdmin) {
    return { name: 'products' }
  }

  if (to.meta.guestOnly && userStore.isLoggedIn) {
    return { name: 'home' }
  }

  return true
})

export default router
