import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import {
  addCartItem,
  clearCartItems,
  deleteCartItem,
  getCart,
  updateCartItem,
  type CartData,
  type CartItem,
  type CartItemUpdate
} from '@/api/cart'

export const useCartStore = defineStore('cart', () => {
  const items = ref<CartItem[]>([])
  const loading = ref(false)
  const initialized = ref(false)

  const totalQuantity = computed(() =>
    items.value.reduce((total, item) => total + item.quantity, 0)
  )
  const selectedItems = computed(() =>
    items.value.filter((item) => item.selected && item.available)
  )
  const selectedQuantity = computed(() =>
    selectedItems.value.reduce((total, item) => total + item.quantity, 0)
  )
  const selectedAmount = computed(() => {
    const amount = selectedItems.value.reduce(
      (total, item) => total + Number(item.unitPrice) * item.quantity,
      0
    )
    return Math.round(amount * 100) / 100
  })

  const applyCart = (cart: CartData) => {
    items.value = cart.items
    initialized.value = true
  }

  const loadCart = async () => {
    loading.value = true
    try {
      const response = await getCart()
      applyCart(response.data.data)
    } finally {
      loading.value = false
    }
  }

  const ensureLoaded = async () => {
    if (!initialized.value && !loading.value) {
      await loadCart()
    }
  }

  const addProduct = async (productId: number, quantity = 1) => {
    const response = await addCartItem(productId, quantity)
    applyCart(response.data.data)
  }

  const updateItem = async (id: number, payload: CartItemUpdate) => {
    const response = await updateCartItem(id, payload)
    applyCart(response.data.data)
  }

  const removeItem = async (id: number) => {
    const response = await deleteCartItem(id)
    applyCart(response.data.data)
  }

  const clearCart = async () => {
    const response = await clearCartItems()
    applyCart(response.data.data)
  }

  const resetCart = () => {
    items.value = []
    initialized.value = false
    loading.value = false
  }

  return {
    items,
    loading,
    initialized,
    totalQuantity,
    selectedItems,
    selectedQuantity,
    selectedAmount,
    loadCart,
    ensureLoaded,
    addProduct,
    updateItem,
    removeItem,
    clearCart,
    resetCart
  }
})
