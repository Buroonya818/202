<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="brand-block">
        <p class="eyebrow">Projex Portal</p>
        <h1>Sign In</h1>
        <p class="subtitle">
          Continue with your existing student, teacher, or admin account. The page now uses the same light palette as the student dashboard while keeping JWT login intact.
        </p>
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

          <div style="display: flex; justify-content: space-between; margin-top: 16px; color: #8a8da8;">
            <div>
              No account yet?
              <router-link to="/register">Create one</router-link>
            </div>
            <el-button type="primary" link @click="openForgotPassword">Forgot Password?</el-button>
          </div>
        </div>

      <el-dialog v-model="forgot.visible" title="Reset Password" width="450px" :close-on-click-modal="false" class="forgot-dialog">
        <div v-if="forgot.step === 1" class="step-content">
          <p class="dialog-desc">Enter your username, email, or phone to find your account.</p>
          <el-input v-model="forgot.account" placeholder="Username / Email / Phone" size="large" />
          <div class="dialog-actions">
            <el-button type="primary" size="large" :loading="forgot.loading" @click="fetchQuestions">Next</el-button>
          </div>
        </div>

        <div v-if="forgot.step === 2" class="step-content">
          <p class="dialog-desc">Answer the security questions to verify your identity.</p>
          <div v-for="(q, index) in forgot.questions" :key="index" class="question-item">
            <label>{{ q }}</label>
            <el-input v-model="forgot.answers[q]" placeholder="Your answer" size="large" />
          </div>
          <div class="dialog-actions">
            <el-button @click="forgot.step = 1">Back</el-button>
            <el-button type="primary" size="large" @click="forgot.step = 3">Next</el-button>
          </div>
        </div>

        <div v-if="forgot.step === 3" class="step-content">
          <p class="dialog-desc">Set a new password for your account.</p>
          <el-input v-model="forgot.newPassword" type="password" show-password placeholder="New Password" size="large" />
          <el-input v-model="forgot.confirmPassword" type="password" show-password placeholder="Confirm New Password" size="large" style="margin-top: 12px;" />
          <div class="dialog-actions">
            <el-button @click="forgot.step = 2">Back</el-button>
            <el-button type="primary" size="large" :loading="forgot.loading" @click="resetPassword">Reset Password</el-button>
          </div>
        </div>
      </el-dialog>

        <div v-if="hintState.visible" class="hint-card">
          <strong>Password hint keyword</strong>
          <p>{{ hintState.keyword }}</p>
          <span>Triggered after 3 failed login attempts.</span>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import api from '@/lib/api'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const form = reactive({
  account: '',
  password: ''
})
const hintState = reactive({
  visible: false,
  keyword: ''
})

const forgot = reactive({
  visible: false,
  step: 1,
  loading: false,
  account: '',
  questions: [],
  answers: {},
  newPassword: '',
  confirmPassword: ''
})

function openForgotPassword() {
  forgot.visible = true
  forgot.step = 1
  forgot.account = ''
  forgot.questions = []
  forgot.answers = {}
  forgot.newPassword = ''
  forgot.confirmPassword = ''
}

async function fetchQuestions() {
  if (!forgot.account.trim()) {
    ElMessage.warning('Please enter your account.')
    return
  }
  forgot.loading = true
  try {
    const response = await api.get(`/auth/security-questions/${forgot.account.trim()}`)
    const { code, data, message } = response.data || {}
    if (code === 200 && data) {
      forgot.questions = data
      forgot.answers = {}
      data.forEach(q => forgot.answers[q] = '')
      forgot.step = 2
    } else {
      ElMessage.error(message || 'Failed to fetch questions.')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Account not found or no security questions set.')
  } finally {
    forgot.loading = true
    forgot.loading = false
  }
}

async function resetPassword() {
  if (!forgot.newPassword || forgot.newPassword !== forgot.confirmPassword) {
    ElMessage.warning('Passwords do not match.')
    return
  }
  forgot.loading = true
  try {
    const response = await api.post('/auth/reset-password', {
      loginId: forgot.account,
      securityQuestions: forgot.answers,
      newPassword: forgot.newPassword
    })
    if (response.data?.code === 200) {
      ElMessage.success('Password reset successfully.')
      forgot.visible = false
    } else {
      ElMessage.error(response.data?.message || 'Reset failed.')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Verification failed.')
  } finally {
    forgot.loading = false
  }
}

const identityRouteMap = {
  STUDENT: '/student',
  TEACHER: '/teacher',
  ADMIN: '/admin'
}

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
    const response = await api.post('/auth/login', {
      loginId: form.account.trim(),
      password: form.password
    })

    const { code, message, data } = response.data || {}
    if (code !== 200 || !data?.token) {
      await handleLoginFailure(message, data)
      return
    }

    userStore.setToken(data.token)

    try {
      const meResponse = await api.get('/auth/me')
      const meData = meResponse.data?.data
      if (meResponse.data?.code === 200 && meData) {
        userStore.setUserInfo(meData)
      } else {
        userStore.setUserInfo({
          accountId: data.accountId,
          identity: data.identity,
          username: data.displayName || data.username
        })
      }
    } catch {
      userStore.setUserInfo({
        accountId: data.accountId,
        identity: data.identity,
        username: data.displayName || data.username
      })
    }

    const targetRoute = identityRouteMap[data.identity]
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
  border-radius: 28px;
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
  letter-spacing: 0.14em;
  text-transform: uppercase;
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
  border-radius: 16px;
  background: #ff6767;
  box-shadow: 0 14px 28px rgba(255, 103, 103, 0.18);
}

.secondary-line {
  margin-top: 16px;
  text-align: center;
  color: #8a8da8;
}

.secondary-line a {
  margin-left: 4px;
  color: #ff6767;
  text-decoration: none;
  font-weight: 700;
}

.hint-card {
  display: grid;
  gap: 6px;
  margin-top: 18px;
  padding: 16px;
  border-radius: 18px;
  background: #fff7e8;
  color: #7d5a00;
}

.hint-card p,
.hint-card span {
  margin: 0;
}

.forgot-dialog .step-content {
  padding: 10px 0;
}

.forgot-dialog .dialog-desc {
  color: #8a8da8;
  margin-bottom: 20px;
  line-height: 1.6;
}

.forgot-dialog .question-item {
  margin-bottom: 20px;
}

.forgot-dialog .question-item label {
  display: block;
  margin-bottom: 8px;
  font-weight: 600;
  color: #23306b;
}

.forgot-dialog .dialog-actions {
  margin-top: 30px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.quick-tip {
  display: grid;
  gap: 8px;
  margin-top: 22px;
  color: #6f738f;
  font-size: 0.88rem;
}

:deep(.el-form-item) {
  margin-bottom: 18px;
}

:deep(.el-input__wrapper) {
  min-height: 50px;
  border-radius: 16px;
  background: #fcfcff;
  box-shadow: inset 0 0 0 1px #ececf2;
}

:deep(.el-input__inner) {
  color: #243168;
}

:deep(.el-input__inner::placeholder) {
  color: #a0a0ad;
}
</style>
