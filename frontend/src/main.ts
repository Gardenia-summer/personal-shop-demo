import { createApp } from 'vue'
import ElementPlus, { ElMessage } from 'element-plus'
import 'element-plus/dist/index.css'

import App from './App.vue'
import { setUnauthorizedHandler } from './api/http'
import router from './router'
import { pinia } from './stores'
import { useCartStore } from './stores/cart'
import { useUserStore } from './stores/user'
import './styles/main.css'

const app = createApp(App)

app.use(pinia)
app.use(router)
app.use(ElementPlus)

setUnauthorizedHandler(async (message) => {
  ElMessage.error(message)
  useUserStore(pinia).clearAuth()
  useCartStore(pinia).resetCart()

  if (router.currentRoute.value.name !== 'login') {
    await router.replace({
      name: 'login',
      query: { redirect: router.currentRoute.value.fullPath }
    })
  }
})

app.mount('#app')
