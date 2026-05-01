<template>
  <el-dialog
    :model-value="modelValue"
    title="Reset Password"
    width="460px"
    :close-on-click-modal="false"
    class="forgot-dialog"
    @close="close"
  >
    <div v-if="step === 1" class="step-content">
      <p class="dialog-desc">Enter your username, email, or phone to find your account.</p>
      <el-input v-model="account" placeholder="Username / Email / Phone" size="large" />
      <div class="dialog-actions">
        <el-button type="primary" size="large" :loading="loading" @click="loadQuestions">Next</el-button>
      </div>
    </div>

    <div v-else-if="step === 2" class="step-content">
      <p class="dialog-desc">Answer both security questions to verify your identity.</p>
      <div v-for="question in questions" :key="question" class="question-item">
        <label>{{ question }}</label>
        <el-input v-model="answers[question]" placeholder="Your answer" size="large" />
      </div>
      <div class="dialog-actions">
        <el-button @click="step = 1">Back</el-button>
        <el-button type="primary" size="large" @click="step = 3">Next</el-button>
      </div>
    </div>

    <div v-else class="step-content">
      <p class="dialog-desc">Set a new password for your account.</p>
      <el-input v-model="newPassword" type="password" show-password placeholder="New Password" size="large" />
      <el-input
        v-model="confirmPassword"
        type="password"
        show-password
        placeholder="Confirm New Password"
        size="large"
        class="confirm-input"
      />
      <div class="dialog-actions">
        <el-button @click="step = 2">Back</el-button>
        <el-button type="primary" size="large" :loading="loading" @click="submitReset">Reset Password</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchSecurityQuestions, resetPassword } from '../api/authApi'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue'])

const step = ref(1)
const loading = ref(false)
const account = ref('')
const questions = ref([])
const answers = reactive({})
const newPassword = ref('')
const confirmPassword = ref('')

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) resetState()
  }
)

function resetState() {
  step.value = 1
  loading.value = false
  account.value = ''
  questions.value = []
  Object.keys(answers).forEach((key) => delete answers[key])
  newPassword.value = ''
  confirmPassword.value = ''
}

function close() {
  emit('update:modelValue', false)
}

async function loadQuestions() {
  const loginId = account.value.trim()
  if (!loginId) {
    ElMessage.warning('Please enter your account.')
    return
  }

  loading.value = true
  try {
    const response = await fetchSecurityQuestions(loginId)
    const { code, data, message } = response.data || {}
    if (code === 200 && Array.isArray(data) && data.length === 2) {
      questions.value = data
      Object.keys(answers).forEach((key) => delete answers[key])
      data.forEach((question) => {
        answers[question] = ''
      })
      step.value = 2
      return
    }
    ElMessage.error(message || 'Failed to fetch security questions.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Account not found or no security questions set.')
  } finally {
    loading.value = false
  }
}

async function submitReset() {
  if (questions.value.some((question) => !answers[question]?.trim())) {
    ElMessage.warning('Please answer both security questions.')
    return
  }
  if (!newPassword.value || newPassword.value.length < 6) {
    ElMessage.warning('Password must be at least 6 characters.')
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    ElMessage.warning('Passwords do not match.')
    return
  }

  loading.value = true
  try {
    const response = await resetPassword({
      loginId: account.value.trim(),
      securityQuestions: Object.fromEntries(questions.value.map((question) => [question, answers[question].trim()])),
      newPassword: newPassword.value
    })
    if (response.data?.code === 200) {
      ElMessage.success('Password reset successfully.')
      close()
      return
    }
    ElMessage.error(response.data?.message || 'Reset failed.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Verification failed.')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.step-content {
  padding: 8px 0;
}

.dialog-desc {
  color: #6f738f;
  margin: 0 0 18px;
  line-height: 1.6;
}

.question-item {
  margin-bottom: 18px;
}

.question-item label {
  display: block;
  margin-bottom: 8px;
  font-weight: 700;
  color: #23306b;
}

.confirm-input {
  margin-top: 12px;
}

.dialog-actions {
  margin-top: 28px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
