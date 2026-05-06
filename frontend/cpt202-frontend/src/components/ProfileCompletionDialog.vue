<template>
  <el-dialog
    v-model="visible"
    title="Complete Your Profile"
    width="500px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="false"
    class="completion-dialog"
    center
  >
    <div class="dialog-intro">
      <el-icon class="welcome-icon" color="#2563eb" size="40"><UserFilled /></el-icon>
      <h3>Welcome to Projex</h3>
      <p>Complete the required details so the system can show the right profile information across applications and project pages.</p>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="completion-form">
      <el-form-item label="Real Name" prop="name">
        <el-input v-model="form.name" placeholder="Your real name" />
      </el-form-item>

      <el-form-item label="Department" prop="department">
        <el-input v-model="form.department" placeholder="e.g. School of AI and Advanced Computing" />
      </el-form-item>

      <template v-if="userStore.identity === 'STUDENT'">
        <el-form-item label="Student Number" prop="studentNo">
          <el-input v-model="form.studentNo" placeholder="e.g. 2001001" />
        </el-form-item>

        <el-form-item label="Major" prop="major">
          <el-input v-model="form.major" placeholder="e.g. Computer Science" />
        </el-form-item>

        <el-form-item label="Grade" prop="grade">
          <el-select v-model="form.grade" placeholder="Select grade" style="width: 100%">
            <el-option label="Freshman" value="FRESHMAN" />
            <el-option label="Sophomore" value="SOPHOMORE" />
            <el-option label="Junior" value="JUNIOR" />
            <el-option label="Senior" value="SENIOR" />
            <el-option label="Graduate" value="GRADUATE" />
          </el-select>
        </el-form-item>
      </template>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button type="primary" size="large" :loading="loading" @click="handleSubmit" class="submit-btn">
          Save and Enter System
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { UserFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import api from '@/lib/api'

const userStore = useUserStore()
const loading = ref(false)
const formRef = ref(null)

const visible = computed(() => !userStore.isProfileComplete && !!userStore.token)

const form = reactive({
  name: '',
  department: '',
  studentNo: '',
  major: '',
  grade: ''
})

watch(
  () => visible.value,
  (next) => {
    if (next) {
      form.name = ''
    }
  },
  { immediate: true }
)

const rules = computed(() => {
  const baseRules = {
    name: [{ required: true, message: 'Please enter your real name', trigger: 'blur' }],
    department: [{ required: true, message: 'Please enter your department', trigger: 'blur' }]
  }

  if (userStore.identity === 'STUDENT') {
    return {
      ...baseRules,
      studentNo: [{ required: true, message: 'Please enter your student number', trigger: 'blur' }],
      major: [{ required: true, message: 'Please enter your major', trigger: 'blur' }],
      grade: [{ required: true, message: 'Please select your grade', trigger: 'change' }]
    }
  }

  return baseRules
})

async function handleSubmit() {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    loading.value = true
    try {
      const payload = {
        name: form.name,
        department: form.department
      }

      if (userStore.identity === 'STUDENT') {
        payload.studentNo = form.studentNo
        payload.major = form.major

        if (form.grade) {
          payload.grade = form.grade
        }
      }

      const response = await api.post('/auth/profile', payload)

      const { code, data, message } = response.data || {}
      if (code === 200 && data) {
        userStore.setUserInfo(data)
        ElMessage.success('Basic info saved. You can complete more details in Profile.')
      } else {
        ElMessage.error(message || 'Save failed.')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || error.message || 'Save failed.')
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.dialog-intro {
  text-align: center;
  margin-bottom: 24px;
}

.dialog-intro h3 {
  margin: 12px 0 6px;
  font-size: 1.25rem;
  color: #1e293b;
}

.dialog-intro p {
  color: #64748b;
  font-size: 0.9rem;
}

.completion-form {
  padding: 0 10px;
}

.submit-btn {
  width: 100%;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  font-weight: 600;
}

:deep(.el-dialog) {
  border-radius: 20px;
  overflow: hidden;
}

:deep(.el-dialog__header) {
  margin-right: 0;
  padding-bottom: 0;
}
</style>
