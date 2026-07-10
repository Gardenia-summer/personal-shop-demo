<template>
  <main class="auth-page">
    <section class="auth-panel" aria-labelledby="login-title">
      <RouterLink class="brand-link" to="/login">
        <Store :size="24" aria-hidden="true" />
        <span>Personal Shop</span>
      </RouterLink>

      <div class="auth-heading">
        <p class="section-label">欢迎回来</p>
        <h1 id="login-title">登录商城 Demo</h1>
        <p>使用账号进入个人商城，继续体验订单与后台权限流程。</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @submit.prevent="submit"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            :prefix-icon="UserRound"
            autocomplete="username"
            placeholder="请输入用户名"
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            :prefix-icon="LockKeyhole"
            autocomplete="current-password"
            placeholder="请输入密码"
            show-password
            type="password"
          />
        </el-form-item>

        <el-button
          class="auth-submit"
          type="primary"
          native-type="submit"
          :loading="loading"
        >
          <LogIn v-if="!loading" :size="18" aria-hidden="true" />
          登录
        </el-button>
      </el-form>

      <div class="demo-accounts">
        <span>测试账号</span>
        <button type="button" @click="fillDemoAccount('user')">user / 123456</button>
        <button type="button" @click="fillDemoAccount('admin')">admin / 123456</button>
      </div>

      <p class="auth-switch">
        还没有账号？
        <RouterLink to="/register">创建账号</RouterLink>
      </p>
    </section>
  </main>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { LockKeyhole, LogIn, Store, UserRound } from '@lucide/vue'

import { useUserStore } from '@/stores/user'
import { getApiErrorMessage, getApiErrorStatus } from '@/utils/apiError'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules: FormRules<typeof form> = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const fillDemoAccount = (username: 'user' | 'admin') => {
  form.username = username
  form.password = '123456'
}

const submit = async () => {
  if (!formRef.value) {
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')

    const redirect = typeof route.query.redirect === 'string'
      && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '/'
    await router.replace(redirect)
  } catch (error) {
    if (getApiErrorStatus(error) !== 401) {
      ElMessage.error(getApiErrorMessage(error, '登录失败，请稍后重试'))
    }
  } finally {
    loading.value = false
  }
}
</script>
