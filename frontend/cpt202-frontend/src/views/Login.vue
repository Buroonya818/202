<template>
  <div class="login-page">
    <div class="ambient ambient-left"></div>
    <div class="ambient ambient-right"></div>

    <div class="login-card">
      <div class="card-copy">
        <p class="eyebrow">Campus talent platform</p>
        <h1>统一登录入口</h1>
        <p class="subtitle">
          使用账号、手机或邮箱进入系统。登录成功后会根据后端返回的真实身份，进入对应的工作台。
        </p>
      </div>

      <el-form class="login-form" @submit.prevent="handleLogin">
        <el-form-item>
          <el-input
            v-model="form.account"
            size="large"
            placeholder="用户名 / 手机 / 邮箱"
            :prefix-icon="User"
          />
        </el-form-item>

        <el-form-item>
          <el-input
            v-model="form.password"
            size="large"
            type="password"
            show-password
            placeholder="请输入密码"
            :prefix-icon="Lock"
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <div class="actions">
          <el-button
            class="login-button"
            type="primary"
            size="large"
            :loading="loading"
            @click="handleLogin"
          >
            登录
          </el-button>
          <div class="register-link">
            还没有账号？<router-link to="/register">立即注册</router-link>
          </div>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import axios from 'axios'
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const form = reactive({
  account: '',
  password: ''
})

const identityRouteMap = {
  STUDENT: '/student',
  TEACHER: '/teacher',
  ADMIN: '/admin'
}

async function handleLogin() {
  if (loading.value) {
    return
  }

  if (!form.account.trim() || !form.password.trim()) {
    ElMessage.warning('请输入账号和密码')
    return
  }

  loading.value = true

  try {
    const response = await axios.post('/api/auth/login', {
      loginId: form.account.trim(),
      password: form.password
    })

    const { code, message, data } = response.data || {}

    if (code !== 200 || !data?.token) {
      ElMessage.error(message || '登录失败')
      return
    }

    userStore.setToken(data.token)
    userStore.setUserInfo({
      accountId: data.accountId,
      identity: data.identity,
      username: data.displayName || data.username
    })

    const targetRoute = identityRouteMap[data.identity]

    if (!targetRoute) {
      ElMessage.error(`未知身份类型: ${data.identity || 'EMPTY'}`)
      userStore.logout()
      return
    }

    ElMessage.success(message || '登录成功')
    await router.push(targetRoute)
  } catch (error) {
    const backendMessage =
      error.response?.data?.message ||
      error.message ||
      '登录请求失败，请检查后端服务是否启动'

    ElMessage.error(backendMessage)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  overflow: hidden;
  background:
    radial-gradient(circle at top, rgba(34, 211, 238, 0.14), transparent 30%),
    radial-gradient(circle at bottom right, rgba(59, 130, 246, 0.18), transparent 28%),
    linear-gradient(135deg, #020617 0%, #0f172a 55%, #111827 100%);
}

.ambient {
  position: absolute;
  border-radius: 999px;
  filter: blur(18px);
  opacity: 0.55;
}

.ambient-left {
  top: 12%;
  left: 10%;
  width: 240px;
  height: 240px;
  background: rgba(34, 211, 238, 0.22);
}

.ambient-right {
  right: 8%;
  bottom: 12%;
  width: 320px;
  height: 320px;
  background: rgba(99, 102, 241, 0.18);
}

.login-card {
  position: relative;
  z-index: 1;
  width: min(100%, 460px);
  padding: 34px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 32px;
  background: rgba(15, 23, 42, 0.58);
  backdrop-filter: blur(26px);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.14),
    0 24px 80px rgba(2, 8, 23, 0.48);
}

.card-copy h1,
.card-copy p {
  margin: 0;
}

.eyebrow {
  color: #67e8f9;
  font-size: 0.8rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.card-copy h1 {
  margin-top: 10px;
  color: #f8fafc;
  font-size: 2rem;
  font-weight: 700;
}

.subtitle {
  margin-top: 12px;
  color: #94a3b8;
  line-height: 1.7;
}

.login-form {
  margin-top: 28px;
}

.actions {
  margin-top: 28px;
  text-align: center;
}

.login-button {
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 18px;
  background: linear-gradient(135deg, #38bdf8, #2563eb);
  box-shadow: 0 14px 28px rgba(37, 99, 235, 0.34);
}

.register-link {
  margin-top: 16px;
  color: #94a3b8;
  font-size: 0.95rem;
}

.register-link a {
  color: #38bdf8;
  text-decoration: none;
  font-weight: 500;
  margin-left: 4px;
}

.register-link a:hover {
  text-decoration: underline;
}

:deep(.el-form-item) {
  margin-bottom: 18px;
}

:deep(.el-input__wrapper) {
  min-height: 48px;
  border-radius: 18px;
  background: rgba(15, 23, 42, 0.75);
  box-shadow:
    inset 0 0 0 1px rgba(148, 163, 184, 0.18),
    0 10px 24px rgba(2, 8, 23, 0.24);
}

:deep(.el-input__inner) {
  color: #e2e8f0;
}

:deep(.el-input__inner::placeholder) {
  color: #64748b;
}

@media (max-width: 640px) {
  .login-page {
    padding: 16px;
  }

  .login-card {
    padding: 24px;
    border-radius: 28px;
  }
}
</style>
