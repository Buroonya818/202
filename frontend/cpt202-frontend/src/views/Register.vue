<template>
  <div class="auth-page">
    <div class="auth-card wide-card">
      <div class="brand-block">
        <p class="eyebrow">Projex Portal</p>
        <h1>Create Account</h1>
        <p class="subtitle">
          Registration still uses the existing `/api/auth/register` endpoint and returns to the JWT login flow after success. The visuals now match the student dashboard system.
        </p>
      </div>

      <el-form
        ref="registerFormRef"
        :model="form"
        :rules="rules"
        class="auth-form"
        label-position="top"
        @submit.prevent="handleRegister"
      >
        <div class="form-grid">
          <el-form-item label="Username" prop="username">
            <el-input v-model="form.username" placeholder="Use pinyin or English name" :prefix-icon="User" />
          </el-form-item>

          <el-form-item label="Email (Optional)" prop="email">
            <el-input v-model="form.email" placeholder="example@domain.com" :prefix-icon="Message" />
          </el-form-item>

          <el-form-item label="Phone (Optional)" prop="phone">
            <el-input v-model="form.phone" placeholder="Contact phone number" :prefix-icon="Iphone" />
          </el-form-item>

          <el-form-item label="Password" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="At least 6 characters" :prefix-icon="Lock" />
          </el-form-item>

          <el-form-item label="Confirm Password" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              show-password
              placeholder="Enter the same password again"
              :prefix-icon="Lock"
            />
          </el-form-item>

          <el-form-item label="Password Hint Keyword" prop="passwordHintKeyword">
            <el-input
              v-model="form.passwordHintKeyword"
              placeholder="Required hint shown after 3 failed attempts"
              :prefix-icon="Edit"
            />
          </el-form-item>

          <el-form-item label="Identity" prop="identity">
            <el-radio-group v-model="form.identity" class="identity-group">
              <el-radio-button label="STUDENT">Student</el-radio-button>
              <el-radio-button label="TEACHER">Teacher</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="Real Name" prop="name">
            <el-input v-model="form.name" placeholder="Your actual name" :prefix-icon="Edit" />
          </el-form-item>

          <el-form-item label="Department" prop="department">
            <el-input v-model="form.department" placeholder="e.g. Computer Science" :prefix-icon="OfficeBuilding" />
          </el-form-item>

          <el-form-item v-if="form.identity === 'STUDENT'" label="Major" prop="major">
            <el-input v-model="form.major" placeholder="e.g. Software Engineering" />
          </el-form-item>
        </div>

        <div class="actions">
          <el-button class="primary-action" type="primary" size="large" :loading="loading" @click="handleRegister">
            Create Account
          </el-button>

          <div class="secondary-line">
            Already have an account?
            <router-link to="/login">Back to sign in</router-link>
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
  confirmPassword: '',
  passwordHintKeyword: '',
  email: '',
  phone: '',
  identity: 'STUDENT',
  name: '',
  department: '',
  major: ''
})

const validateConfirmPassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('Please confirm your password'))
    return
  }
  if (value !== form.password) {
    callback(new Error('Passwords do not match'))
    return
  }
  callback()
}

const validateOptionalPhone = (_rule, value, callback) => {
  if (!value) {
    callback()
    return
  }
  if (!/^[0-9+\-()\s]{7,20}$/.test(value)) {
    callback(new Error('Please enter a valid phone number'))
    return
  }
  callback()
}

const validateMajor = (_rule, value, callback) => {
  if (form.identity === 'STUDENT' && !value?.trim()) {
    callback(new Error('Please enter your major'))
    return
  }
  callback()
}

const rules = {
  username: [
    { required: true, message: 'Please enter a username', trigger: 'blur' },
    { min: 3, max: 20, message: 'Username length must be between 3 and 20', trigger: 'blur' }
  ],
  password: [
    { required: true, message: 'Please enter a password', trigger: 'blur' },
    { min: 6, message: 'Password must be at least 6 characters', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: ['blur', 'change'] }],
  passwordHintKeyword: [{ required: true, message: 'Please enter a password hint keyword', trigger: 'blur' }],
  email: [{ type: 'email', message: 'Please enter a valid email', trigger: 'blur' }],
  phone: [{ validator: validateOptionalPhone, trigger: 'blur' }],
  identity: [{ required: true, message: 'Please choose an identity', trigger: 'change' }],
  name: [{ required: true, message: 'Please enter your real name', trigger: 'blur' }],
  department: [{ required: true, message: 'Please enter your department', trigger: 'blur' }],
  major: [{ validator: validateMajor, trigger: 'blur' }]
}

async function handleRegister() {
  if (!registerFormRef.value || loading.value) return

  const valid = await registerFormRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const payload = {
      ...form,
      username: form.username.trim(),
      email: form.email.trim() || null,
      phone: form.phone.trim() || null,
      passwordHintKeyword: form.passwordHintKeyword.trim()
    }
    const response = await api.post('/auth/register', payload)
    const { code, message } = response.data || {}

    if (code === 200) {
      ElMessage.success('Registration successful. Redirecting to login.')
      setTimeout(() => {
        router.push('/login')
      }, 1000)
      return
    }

    ElMessage.error(message || 'Registration failed.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || 'Registration request failed.')
  } finally {
    loading.value = false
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
  padding: 36px;
  border: 1px solid #ebebf2;
  border-radius: 28px;
  background: #ffffff;
  box-shadow: 0 24px 64px rgba(31, 36, 82, 0.08);
}

.wide-card {
  width: min(100%, 760px);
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

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 24px;
}

.identity-group {
  width: 100%;
}

.actions {
  margin-top: 24px;
  text-align: center;
}

.primary-action {
  width: 100%;
  max-width: 320px;
  height: 50px;
  border: none;
  border-radius: 16px;
  background: #ff6767;
  box-shadow: 0 14px 28px rgba(255, 103, 103, 0.18);
}

.secondary-line {
  margin-top: 16px;
  color: #8a8da8;
}

.secondary-line a {
  margin-left: 4px;
  color: #ff6767;
  text-decoration: none;
  font-weight: 700;
}

:deep(.el-form-item__label) {
  color: #6f738f !important;
  font-weight: 600;
}

:deep(.el-input__wrapper) {
  min-height: 46px;
  border-radius: 14px;
  background: #fcfcff;
  box-shadow: inset 0 0 0 1px #ececf2;
}

:deep(.el-radio-button__inner) {
  min-width: 120px;
  border-radius: 12px;
}

@media (max-width: 720px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .auth-card {
    padding: 24px;
  }
}
</style>
