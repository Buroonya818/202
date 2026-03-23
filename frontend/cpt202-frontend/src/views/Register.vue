<template>
  <div class="register-page">
    <div class="ambient ambient-left"></div>
    <div class="ambient ambient-right"></div>

    <div class="register-card">
      <div class="card-copy">
        <p class="eyebrow">项目双选演示系统</p>
        <h1>新用户注册</h1>
        <p class="subtitle">
          页面仍然使用现有的 `/api/auth/register` 接口，不额外新增后端逻辑。注册成功后会自动返回登录页。
        </p>
      </div>

      <el-form
        ref="registerFormRef"
        :model="form"
        :rules="rules"
        class="register-form"
        label-position="top"
        @submit.prevent="handleRegister"
      >
        <div class="form-grid">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="建议使用拼音或英文名" :prefix-icon="User" />
          </el-form-item>

          <el-form-item label="电子邮箱" prop="email">
            <el-input v-model="form.email" placeholder="example@domain.com" :prefix-icon="Message" />
          </el-form-item>

          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="请输入联系电话" :prefix-icon="Iphone" />
          </el-form-item>

          <el-form-item label="登录密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="至少 6 位字符"
              :prefix-icon="Lock"
            />
          </el-form-item>

          <el-form-item label="身份类型" prop="identity">
            <el-radio-group v-model="form.identity" class="identity-group">
              <el-radio-button label="STUDENT">学生</el-radio-button>
              <el-radio-button label="TEACHER">教师</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="真实姓名" prop="name">
            <el-input v-model="form.name" placeholder="请输入真实姓名" :prefix-icon="Edit" />
          </el-form-item>

          <el-form-item label="院系" prop="department">
            <el-input v-model="form.department" placeholder="例如：人工智能学院" :prefix-icon="OfficeBuilding" />
          </el-form-item>

          <el-form-item v-if="form.identity === 'STUDENT'" label="专业">
            <el-input v-model="form.major" placeholder="例如：计算机科学与技术" />
          </el-form-item>
        </div>

        <div class="actions">
          <el-button class="register-button" type="primary" size="large" :loading="loading" @click="handleRegister">
            立即创建账号
          </el-button>

          <div class="login-link">
            已有账号？
            <router-link to="/login">返回登录</router-link>
          </div>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Edit, Iphone, Lock, Message, OfficeBuilding, User } from '@element-plus/icons-vue'
import api from '@/lib/api'

const router = useRouter()
const registerFormRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  email: '',
  phone: '',
  identity: 'STUDENT',
  name: '',
  department: '',
  major: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度需在 3 到 20 个字符之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少为 6 位', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^[0-9+\-()\s]{7,20}$/, message: '请输入正确的电话号码', trigger: 'blur' }
  ],
  identity: [{ required: true, message: '请选择身份类型', trigger: 'change' }],
  name: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  department: [{ required: true, message: '请输入院系', trigger: 'blur' }]
}

async function handleRegister() {
  if (!registerFormRef.value || loading.value) return

  const valid = await registerFormRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const response = await api.post('/auth/register', { ...form })
    const { code, message } = response.data || {}

    if (code === 200) {
      ElMessage.success('注册成功，正在返回登录页。')
      setTimeout(() => {
        router.push('/login')
      }, 1200)
      return
    }

    ElMessage.error(message || '注册失败。')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '注册请求失败。')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px 20px;
  overflow-x: hidden;
  background:
    radial-gradient(circle at top right, rgba(34, 211, 238, 0.12), transparent 35%),
    radial-gradient(circle at bottom left, rgba(59, 130, 246, 0.15), transparent 30%),
    linear-gradient(135deg, #020617 0%, #0f172a 55%, #111827 100%);
}

.ambient {
  position: absolute;
  border-radius: 999px;
  filter: blur(24px);
  opacity: 0.45;
}

.ambient-left {
  top: 5%;
  left: -50px;
  width: 300px;
  height: 300px;
  background: rgba(34, 211, 238, 0.18);
}

.ambient-right {
  right: -80px;
  bottom: 5%;
  width: 400px;
  height: 400px;
  background: rgba(99, 102, 241, 0.15);
}

.register-card {
  position: relative;
  z-index: 1;
  width: min(100%, 720px);
  padding: 40px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 36px;
  background: rgba(15, 23, 42, 0.6);
  backdrop-filter: blur(30px);
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);
}

.card-copy h1 {
  margin: 12px 0 0;
  color: #f8fafc;
  font-size: 2.2rem;
  font-weight: 700;
}

.eyebrow {
  color: #67e8f9;
  font-size: 0.85rem;
  letter-spacing: 0.15em;
}

.subtitle {
  margin-top: 14px;
  color: #94a3b8;
  line-height: 1.6;
}

.register-form {
  margin-top: 32px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 24px;
}

.identity-group {
  width: 100%;
}

:deep(.el-radio-button__inner) {
  width: 100px;
}

.actions {
  margin-top: 40px;
  text-align: center;
}

.register-button {
  width: 100%;
  max-width: 320px;
  height: 52px;
  border: none;
  border-radius: 20px;
  background: linear-gradient(135deg, #06b6d4, #3b82f6);
  font-weight: 600;
  box-shadow: 0 15px 30px rgba(59, 130, 246, 0.3);
}

.login-link {
  margin-top: 20px;
  color: #94a3b8;
  font-size: 0.95rem;
}

.login-link a {
  color: #38bdf8;
  text-decoration: none;
  font-weight: 500;
  margin-left: 4px;
}

.login-link a:hover {
  text-decoration: underline;
}

:deep(.el-form-item__label) {
  color: #cbd5e1 !important;
  font-weight: 500;
  padding-bottom: 6px;
}

:deep(.el-input__wrapper) {
  background: rgba(2, 6, 23, 0.45);
  border-radius: 12px;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.1);
  min-height: 44px;
}

:deep(.el-input__inner) {
  color: #f1f5f9;
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .register-card {
    padding: 24px;
    border-radius: 24px;
  }
}
</style>
