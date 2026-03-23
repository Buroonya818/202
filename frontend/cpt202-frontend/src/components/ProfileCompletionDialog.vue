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
      <h3>欢迎来到校园人才平台</h3>
      <p>为了给您提供更好的服务，请先完善您的基础信息。</p>
    </div>

    <el-form 
      ref="formRef" 
      :model="form" 
      :rules="rules" 
      label-position="top"
      class="completion-form"
    >
      <el-form-item label="真实姓名" prop="name">
        <el-input v-model="form.name" placeholder="请输入您的真实姓名" />
      </el-form-item>

      <el-form-item label="所属院系" prop="department">
        <el-input v-model="form.department" placeholder="例如：计算机学院" />
      </el-form-item>

      <template v-if="userStore.identity === 'STUDENT'">
        <el-form-item label="所学专业" prop="major">
          <el-input v-model="form.major" placeholder="例如：软件工程" />
        </el-form-item>

        <el-form-item label="当前年级" prop="grade">
          <el-select v-model="form.grade" placeholder="请选择年级" style="width: 100%">
            <el-option label="大一 (Freshman)" value="FRESHMAN" />
            <el-option label="大二 (Sophomore)" value="SOPHOMORE" />
            <el-option label="大三 (Junior)" value="JUNIOR" />
            <el-option label="大四 (Senior)" value="SENIOR" />
            <el-option label="研究生 (Graduate)" value="GRADUATE" />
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
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { UserFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const userStore = useUserStore()
const loading = ref(false)
const formRef = ref(null)

// 只要 profile 不完整就显示
const visible = computed(() => !userStore.isProfileComplete && !!userStore.token)

const form = reactive({
  name: '',
  department: '',
  major: '',
  grade: ''
})

const rules = computed(() => {
  const baseRules = {
    name: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
    department: [{ required: true, message: '请输入所属院系', trigger: 'blur' }]
  }
  
  if (userStore.identity === 'STUDENT') {
    return {
      ...baseRules,
      major: [{ required: true, message: '请输入所学专业', trigger: 'blur' }],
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
      const response = await axios.post('/api/auth/profile', {
        name: form.name,
        department: form.department,
        major: form.major,
        grade: form.grade
      })

      const { code, data, message } = response.data || {}
      
      if (code === 200 && data) {
        // 更新 Store，这会自动触发 visible 的重新计算并关闭弹窗
        userStore.setUserInfo(data)
        ElMessage.success('个人信息完善成功！')
      } else {
        ElMessage.error(message || '操作失败')
      }
    } catch (error) {
      ElMessage.error('网络错误或服务器响应失败')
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
