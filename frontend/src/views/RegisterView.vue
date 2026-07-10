<template>
  <main class="auth-page">
    <section class="auth-panel auth-panel-wide" aria-labelledby="register-title">
      <RouterLink class="brand-link" to="/login">
        <Store :size="24" aria-hidden="true" />
        <span>Personal Shop</span>
      </RouterLink>

      <div class="auth-heading">
        <p class="section-label">创建账号</p>
        <h1 id="register-title">注册商城 Demo</h1>
        <p>注册账号默认获得普通用户权限，密码会使用 BCrypt 加密保存。</p>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @submit.prevent="submit"
      >
        <div class="form-grid">
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              :prefix-icon="UserRound"
              autocomplete="username"
              placeholder="3-50 位字母、数字或下划线"
            />
          </el-form-item>

          <el-form-item label="邮箱（选填）" prop="email">
            <el-input
              v-model="form.email"
              :prefix-icon="Mail"
              autocomplete="email"
              placeholder="name@example.com"
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              :prefix-icon="LockKeyhole"
              autocomplete="new-password"
              placeholder="至少 6 位"
              show-password
              type="password"
            />
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              :prefix-icon="ShieldCheck"
              autocomplete="new-password"
              placeholder="再次输入密码"
              show-password
              type="password"
            />
          </el-form-item>

          <el-form-item class="form-grid-full" label="手机号（选填）" prop="phone">
            <el-input
              v-model="form.phone"
              :prefix-icon="Phone"
              autocomplete="tel"
              placeholder="请输入手机号"
            />
          </el-form-item>
        </div>

        <el-button
          class="auth-submit"
          type="primary"
          native-type="submit"
          :loading="loading"
        >
          <UserPlus v-if="!loading" :size="18" aria-hidden="true" />
          创建账号
        </el-button>
      </el-form>

      <p class="auth-switch">
        已有账号？
        <RouterLink to="/login">返回登录</RouterLink>
      </p>
    </section>
  </main>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  LockKeyhole,
  Mail,
  Phone,
  ShieldCheck,
  Store,
  UserPlus,
  UserRound
} from '@lucide/vue'

import { useUserStore } from '@/stores/user'
import { getApiErrorMessage } from '@/utils/apiError'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  email: '',
  phone: '',
  password: '',
  confirmPassword: ''
})

const validateConfirmPassword = (
  _rule: unknown,
  value: string,
  callback: (error?: Error) => void
) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules: FormRules<typeof form> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度必须为 3-50 个字符', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]+$/, message: '只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  phone: [{ max: 20, message: '手机号不能超过 20 个字符', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 72, message: '密码长度必须为 6-72 个字符', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }]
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
    await userStore.register({
      username: form.username,
      password: form.password,
      email: form.email || undefined,
      phone: form.phone || undefined
    })
    ElMessage.success('注册成功，请登录')
    await router.replace({ name: 'login' })
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '注册失败，请稍后重试'))
  } finally {
    loading.value = false
  }
}
</script>
