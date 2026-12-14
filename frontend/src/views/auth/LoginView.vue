<!-- 登入頁 -->
<script setup lang="ts">
import { toTypedSchema } from '@vee-validate/yup'
import { useForm } from 'vee-validate'
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { object, string } from 'yup'

import { ErrorCode } from '@/enums/error-code'
import { login } from '@/services/auth-service'
import { ApiError } from '@/services/http/api-error'
import { useAuthStore } from '@/stores/auth'
import { validateOnBlur } from '@/utils/form-field'
import { safeRedirect } from '@/utils/safe-redirect'

// 須與 API.md「欄位驗證規則」一致
const loginFormSchema = object({
  email: string()
    .trim()
    .required('請輸入 Email')
    .email('Email 格式不正確')
    .max(255, 'Email 不可超過 255 字'),
  password: string().required('請輸入密碼'),
})

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loginError = ref('')

const { defineField, errors, handleSubmit, isSubmitting, setFieldError } = useForm({
  validationSchema: toTypedSchema(loginFormSchema),
  initialValues: { email: '', password: '' },
})

const [email, emailAttrs] = defineField('email', validateOnBlur)
const [password, passwordAttrs] = defineField('password', validateOnBlur)

/** 登入後前往原本的頁面，沒有時前往首頁 */
const onSubmit = handleSubmit(async (values) => {
  loginError.value = ''
  try {
    const { accessToken, user } = await login(values)
    auth.setSession({ accessToken, user })
  } catch (error) {
    showError(error)
    return
  }
  await router.replace(safeRedirect(route.query.redirect))
})

/** 顯示登入失敗的訊息與欄位錯誤 */
const showError = (error: unknown) => {
  if (!(error instanceof ApiError)) {
    throw error
  }
  if (error.code === ErrorCode.INVALID_CREDENTIALS) {
    loginError.value = error.message
  }
  for (const { field, message } of error.errors) {
    if (field === 'email' || field === 'password') {
      setFieldError(field, message)
    }
  }
}
</script>

<template>
  <main class="login">
    <section class="login__card">
      <h1 class="login__title">Blog Admin System</h1>

      <el-alert
        v-if="loginError"
        class="login__error"
        type="error"
        :title="loginError"
        :closable="false"
        show-icon
      />

      <el-form label-position="top" size="large" novalidate @submit.prevent="onSubmit">
        <el-form-item label="Email" :error="errors.email">
          <el-input
            v-model="email"
            v-bind="emailAttrs"
            name="email"
            type="email"
            autocomplete="username"
            autofocus
          />
        </el-form-item>
        <el-form-item label="密碼" :error="errors.password">
          <el-input
            v-model="password"
            v-bind="passwordAttrs"
            name="password"
            type="password"
            autocomplete="current-password"
            show-password
          />
        </el-form-item>
        <el-button
          class="login__submit"
          type="primary"
          native-type="submit"
          size="large"
          :loading="isSubmitting"
        >
          登入
        </el-button>
      </el-form>
    </section>
  </main>
</template>

<style scoped>
.login {
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100%;
  padding: 24px 16px;
  background:
    radial-gradient(60% 55% at 0% 30%, #dcff9c80, transparent 70%),
    radial-gradient(60% 55% at 100% 30%, #dcff9c80, transparent 70%),
    linear-gradient(180deg, #b4f3ff 0%, #dcfcec 40%, #fff 82%);
}

.login__card {
  position: relative;
  box-sizing: border-box;
  width: 100%;
  max-width: 400px;
  padding: 40px 36px;
  overflow: hidden;
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 8px 28px #0a4fe01f;
}

.login__card::after {
  position: absolute;
  inset: auto 0 0;
  height: 6px;
  content: '';
  background: var(--app-brand-line);
}

.login__title {
  width: fit-content;
  padding-bottom: 6px;
  margin: 0 auto 28px;
  font-size: 26px;
  border-bottom: 4px solid var(--app-accent);
}

.login__error {
  margin-bottom: 20px;
}

.login :deep(.el-form-item) {
  margin-bottom: 32px;
}

.login__submit {
  width: 100%;
}
</style>
