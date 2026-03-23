<template>
  <el-dialog
    v-model="visible"
    title="完善个人信息"
    width="500px"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="false"
    class="completion-dialog"
    center
  >
    <div class="dialog-intro">
      <el-icon class="welcome-icon" color="#2563eb" size="40"><UserFilled /></el-icon>
      <h3>欢迎来到项目双选平台</h3>
      <p>为了让系统正确展示你的身份信息，请先完善基础资料。</p>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="completion-form">
      <el-form-item label="真实姓名" prop="name">
        <el-input v-model="form.name" placeholder="请输入真实姓名" />
      </el-form-item>

      <el-form-item label="院系" prop="department">
        <el-input v-model="form.department" placeholder="例如：智能工程学院" />
      </el-form-item>

      <template v-if="userStore.identity === 'STUDENT'">
        <el-form-item label="专业" prop="major">
          <el-input v-model="form.major" placeholder="例如：计算机科学与技术" />
        </el-form-item>

        <el-form-item label="年级" prop="grade">
          <el-select v-model="form.grade" placeholder="请选择年级" style="width: 100%">
            <el-option label="大一" value="FRESHMAN" />
            <el-option label="大二" value="SOPHOMORE" />
            <el-option label="大三" value="JUNIOR" />
            <el-option label="大四" value="SENIOR" />
            <el-option label="研究生" value="GRADUATE" />
          </el-select>
        </el-form-item>
      </template>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button type="primary" size="large" :loading="loading" @click="handleSubmit" class="submit-btn">
          保存并进入系统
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
  major: '',
  grade: ''
})

watch(
  () => visible.value,
  (next) => {
    if (next) {
      form.name = userStore.username || ''
    }
  },
  { immediate: true }
)

const rules = computed(() => {
  const baseRules = {
    name: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
    department: [{ required: true, message: '请输入院系', trigger: 'blur' }]
  }

  if (userStore.identity === 'STUDENT') {
    return {
      ...baseRules,
      major: [{ required: true, message: '请输入专业', trigger: 'blur' }],
      grade: [{ required: true, message: '请选择年级', trigger: 'change' }]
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
      const response = await api.post('/auth/profile', {
        name: form.name,
        department: form.department,
        major: form.major,
        grade: form.grade
      })

      const { code, data, message } = response.data || {}
      if (code === 200 && data) {
        userStore.setUserInfo(data)
        ElMessage.success('个人信息已完善。')
      } else {
        ElMessage.error(message || '保存失败。')
      }
    } catch (error) {
      ElMessage.error(error.response?.data?.message || error.message || '保存失败。')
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
