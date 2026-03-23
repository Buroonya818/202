<template>
  <div class="login-page">
    <div class="login-card">
      <div class="intro">
        <p class="eyebrow">项目双选演示系统</p>
        <h1>统一登录入口</h1>
        <p class="subtitle">
          使用现有前后端接口完成登录、注册和资料补全过程。没有账号时，可直接前往注册页面创建学生或教师账号。
        </p>
      </div>

      <el-form class="login-form" @submit.prevent="handleLogin">
        <el-form-item>
          <el-input
            v-model="form.account"
            size="large"
            placeholder="用户名 / 邮箱 / 手机号"
            :prefix-icon="User"
          />
        </el-form-item>

        <el-form-item>
          <el-input
            v-model="form.password"
            size="large"
            type="password"
            show-password
            placeholder="密码"
            :prefix-icon="Lock"
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <div class="actions">
          <el-button class="login-button" type="primary" size="large" :loading="loading" @click="handleLogin">
            登录
          </el-button>
          <div class="register-link">
            还没有账号？
            <router-link to="/register">立即注册</router-link>
          </div>
        </div>

        <div class="quick-tip">
          <span>学生账号：`kanon.zhang24` / `Password123!`</span>
          <span>教师账号：`prof.sun` / `Password123!`</span>
          <span>管理员账号：`ADMIN` / `Xjtu2026!`</span>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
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

const identityRouteMap = {
  STUDENT: '/student',
  TEACHER: '/teacher',
  ADMIN: '/admin'
}

async function handleLogin() {
  if (loading.value) return

  if (!form.account.trim() || !form.password.trim()) {
    ElMessage.warning('请输入账号和密码。')
    return
  }

  loading.value = true
  try {
    const response = await api.post('/auth/login', {
      loginId: form.account.trim(),
      password: form.password
    })

    const { code, message, data } = response.data || {}
    if (code !== 200 || !data?.token) {
      ElMessage.error(message || '登录失败。')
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
      ElMessage.error(`暂不支持的身份类型：${data.identity || 'EMPTY'}`)
      userStore.logout()
      return
    }

    ElMessage.success(message || '登录成功。')
    await router.push(targetRoute)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '登录请求失败。')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(circle at 15% 20%, rgba(56, 189, 248, 0.2), transparent 24%),
    radial-gradient(circle at 85% 78%, rgba(245, 158, 11, 0.18), transparent 26%),
    linear-gradient(135deg, #07111f 0%, #0f172a 60%, #111827 100%);
}

.login-card {
  width: min(100%, 480px);
  padding: 32px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  border-radius: 28px;
  background: rgba(15, 23, 42, 0.8);
  box-shadow: 0 24px 80px rgba(2, 8, 23, 0.45);
}

.eyebrow,
.intro h1,
.subtitle {
  margin: 0;
}

.eyebrow {
  color: #7dd3fc;
  font-size: 0.78rem;
  letter-spacing: 0.14em;
}

.intro h1 {
  margin-top: 12px;
  font-size: 2rem;
  color: #f8fafc;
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
  margin-top: 8px;
}

.login-button {
  width: 100%;
  height: 48px;
  border: none;
  border-radius: 18px;
  background: linear-gradient(135deg, #0ea5e9, #2563eb);
}

.quick-tip {
  display: grid;
  gap: 8px;
  margin-top: 18px;
  color: #cbd5e1;
  font-size: 0.85rem;
}

.register-link {
  margin-top: 16px;
  text-align: center;
  color: #94a3b8;
}

.register-link a {
  margin-left: 4px;
  color: #38bdf8;
  text-decoration: none;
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
  background: rgba(15, 23, 42, 0.72);
  box-shadow:
    inset 0 0 0 1px rgba(148, 163, 184, 0.16),
    0 10px 24px rgba(2, 8, 23, 0.22);
}

:deep(.el-input__inner) {
  color: #e2e8f0;
}

:deep(.el-input__inner::placeholder) {
  color: #64748b;
}
</style>
