<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="brand-block">
        <p class="eyebrow">Module 1 · Projex Portal</p>
        <h1>Sign In</h1>
        <p class="subtitle">Use your account credentials to enter the student, teacher, or admin workspace.</p>
      </div>

      <el-form class="auth-form" @submit.prevent="handleLogin">
        <el-form-item>
          <el-input
            v-model="form.account"
            size="large"
            placeholder="Username / Email / Phone"
            :prefix-icon="User"
          />
        </el-form-item>

        <el-form-item>
          <el-input
            v-model="form.password"
            size="large"
            type="password"
            show-password
            placeholder="Password"
            :prefix-icon="Lock"
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <div class="actions">
          <el-button class="primary-action" type="primary" size="large" :loading="loading" @click="handleLogin">
            Sign In
          </el-button>

          <div class="secondary-row">
            <span>
              No account yet?
              <router-link to="/register">Create one</router-link>
            </span>
            <el-button type="primary" link @click="forgotVisible = true">Forgot Password?</el-button>
          </div>
        </div>

        <div v-if="hintState.visible" class="hint-card">
          <strong>Password hint keyword</strong>
          <p>{{ hintState.keyword }}</p>
          <span>Triggered after 3 failed login attempts.</span>
        </div>
      </el-form>
    </div>

    <ForgotPasswordDialog v-model="forgotVisible" />
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import ForgotPasswordDialog from '../components/ForgotPasswordDialog.vue'
import { fetchCurrentUser, login } from '../api/authApi'
import { resolveIdentityRoute } from '../utils/authRouting'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const forgotVisible = ref(false)

const form = reactive({
  account: '',
  password: ''
})

const hintState = reactive({
  visible: false,
  keyword: ''
})

async function handleLogin() {
  if (loading.value) return

  if (!form.account.trim() || !form.password.trim()) {
    ElMessage.warning('Please enter both account and password.')
    return
  }

  loading.value = true
  hintState.visible = false
  hintState.keyword = ''
  try {
    const response = await login({
      loginId: form.account.trim(),
      password: form.password
    })

    const { code, message, data } = response.data || {}
    if (code !== 200 || !data?.token) {
      await handleLoginFailure(message, data)
      return
    }

    userStore.setToken(data.token)
    await hydrateCurrentUser(data)

    const targetRoute = resolveIdentityRoute(data.identity)
    if (!targetRoute) {
      ElMessage.error(`Unsupported identity: ${data.identity || 'EMPTY'}`)
      userStore.logout()
      return
    }

    ElMessage.success(message || 'Login successful.')
    const redirect = router.currentRoute.value.query.redirect
    if (redirect && typeof redirect === 'string' && redirect.startsWith('/')) {
      await router.push(redirect)
    } else {
      await router.push(targetRoute)
    }
  } catch (error) {
    const responseData = error.response?.data
    await handleLoginFailure(responseData?.message || error.message || 'Login request failed.', responseData?.data)
  } finally {
    loading.value = false
  }
}

async function hydrateCurrentUser(loginData) {
  try {
    const meResponse = await fetchCurrentUser()
    const meData = meResponse.data?.data
    if (meResponse.data?.code === 200 && meData) {
      userStore.setUserInfo(meData)
      return
    }
  } catch {
    // Fall back to the login response below.
  }

  userStore.setUserInfo({
    accountId: loginData.accountId,
    identity: loginData.identity,
    username: loginData.displayName || loginData.username
  })
}

async function handleLoginFailure(message, data) {
  ElMessage.error(message || 'Login failed.')
  if (data?.hintTriggered && data?.passwordHintKeyword) {
    hintState.visible = true
    hintState.keyword = data.passwordHintKeyword
    await ElMessageBox.alert(
      `Password hint keyword: ${data.passwordHintKeyword}`,
      'Password hint triggered',
      { confirmButtonText: 'OK', type: 'info' }
    )
  }
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(circle at top left, rgba(255, 103, 103, 0.14), transparent 22%),
    radial-gradient(circle at bottom right, rgba(35, 48, 107, 0.1), transparent 20%),
    linear-gradient(135deg, #f8f6f9 0%, #f5f6fa 58%, #fff7f7 100%);
}

.auth-card {
  width: min(100%, 520px);
  padding: 36px;
  border: 1px solid #ebebf2;
  border-radius: 24px;
  background: #ffffff;
  box-shadow: 0 24px 64px rgba(31, 36, 82, 0.08);
}

.brand-block h1,
.eyebrow,
.subtitle {
  margin: 0;
}

.eyebrow {
  color: #ff6767;
  font-size: 0.8rem;
  font-weight: 800;
  letter-spacing: 0;
}

.brand-block h1 {
  margin-top: 12px;
  font-size: 2.1rem;
  color: #23306b;
}

.subtitle {
  margin-top: 14px;
  color: #8a8da8;
  line-height: 1.7;
}

.auth-form {
  margin-top: 28px;
}

.actions {
  margin-top: 8px;
}

.primary-action {
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 14px;
  background: #ff6767;
  box-shadow: 0 14px 28px rgba(255, 103, 103, 0.18);
}

.secondary-row {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  margin-top: 16px;
  color: #8a8da8;
}

.secondary-row a {
  color: #ff6767;
  text-decoration: none;
  font-weight: 700;
}

.hint-card {
  display: grid;
  gap: 6px;
  margin-top: 18px;
  padding: 16px;
  border-radius: 16px;
  background: #fff7e8;
  color: #7d5a00;
}

.hint-card p,
.hint-card span {
  margin: 0;
}

:deep(.el-form-item) {
  margin-bottom: 18px;
}

:deep(.el-input__wrapper) {
  min-height: 50px;
  border-radius: 14px;
  background: #fcfcff;
  box-shadow: inset 0 0 0 1px #ececf2;
}

@media (max-width: 560px) {
  .secondary-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .auth-card {
    padding: 24px;
  }
}
</style>
