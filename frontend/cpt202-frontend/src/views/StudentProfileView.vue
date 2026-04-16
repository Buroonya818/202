<template>
  <section>
    <section class="page-title">
      <h2>个人资料设置</h2>
      <p>请先完善必填信息，再开始新的项目申请。</p>
    </section>

    <section class="profile-vertical-layout" style="display: flex; flex-direction: column; gap: 24px; padding-bottom: 100px;">
      <div class="profile-card main-profile-card">
        <div class="profile-card-top">
          <img :src="avatarPreview" alt="profile avatar" class="large-avatar">
          <div class="profile-summary">
            <h3>{{ profileForm.name || userStore.username || 'Student User' }}</h3>
            <p>{{ text(profileForm.major) || 'Student Profile' }}</p>
            <span class="student-id">学号：{{ profileForm.studentNo || '未填写' }}</span>
          </div>
          <div class="photo-actions">
            <button class="secondary-btn" @click="triggerAvatarUpload">编辑头像</button>
            <button class="ghost-btn avatar-remove-btn" :disabled="!hasCustomAvatar" @click="removeAvatar">删除</button>
            <input ref="avatarInputRef" type="file" accept="image/*" style="display: none;" @change="handleAvatarChange">
          </div>
        </div>
        <div class="progress-section">
          <div class="progress-header">
            <span>基本信息完整度</span>
            <strong>{{ completionPercent(profileForm) }}%</strong>
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: `${completionPercent(profileForm)}%` }"></div>
          </div>
        </div>
      </div>

      <div class="form-panel large-panel" style="width: 100%;">
        <div class="panel-header">
          <h3>基本信息</h3>
        </div>
        <div class="form-grid-inner">
          <div class="form-group">
            <label>学生姓名 *</label>
            <input v-model="profileForm.name" type="text">
            <p v-if="errors.name" class="field-error">此字段为必填项</p>
          </div>
          <div class="form-group">
            <label>学号 *</label>
            <input v-model="profileForm.studentNo" type="text">
            <p v-if="errors.studentNo" class="field-error">此字段为必填项</p>
          </div>
          <div class="form-group">
            <label>电子邮件 *</label>
            <input v-model="profileForm.email" type="email">
            <p v-if="errors.email" class="field-error">此字段为必填项</p>
          </div>
          <div class="form-group">
            <label>电话 *</label>
            <input v-model="profileForm.phone" type="text">
            <p v-if="errors.phone" class="field-error">此字段为必填项</p>
            <p v-else-if="phoneInvalid" class="field-error">电话号码格式无效</p>
          </div>
          <div class="form-group">
            <label>联系地址</label>
            <input v-model="profileForm.contactAddress" type="text">
            <p v-if="addressInvalid" class="field-error">联系地址格式无效</p>
          </div>
          <div class="form-group">
            <label>院系</label>
            <input v-model="profileForm.department" type="text">
          </div>
          <div class="form-group">
            <label>专业</label>
            <input v-model="profileForm.major" type="text">
          </div>
          <div class="form-group">
            <label>年级</label>
            <select v-model="profileForm.grade">
              <option value="FRESHMAN">Year 1</option>
              <option value="SOPHOMORE">Year 2</option>
              <option value="JUNIOR">Year 3</option>
              <option value="SENIOR">Year 4</option>
              <option value="GRADUATE">Graduate</option>
            </select>
          </div>
        </div>
      </div>

      <div class="form-panel large-panel" style="width: 100%;">
        <div class="panel-header">
          <h3>个人简介</h3>
        </div>
        <div class="form-group full-width">
          <label>Personal Statement</label>
          <textarea v-model="profileForm.profileSummary" rows="6" placeholder="Write a short profile summary..."></textarea>
        </div>
      </div>

      <div class="form-panel" style="width: 100%;">
        <div class="panel-header">
          <div style="display: flex; justify-content: space-between; align-items: center; width: 100%;">
            <h3>文档</h3>
            <span style="color: #8c90a8; font-size: 13px;">{{ resumeItems.length ? '已上传 1 份简历' : '尚未上传简历' }}</span>
          </div>
        </div>

        <input ref="resumeInputRef" type="file" accept="application/pdf,.pdf" style="display: none;" @change="handleResumeFileChange">
        <div class="upload-box" style="cursor: pointer; margin-bottom: 20px;" @click="resumeInputRef?.click()">
          <el-icon size="28"><UploadFilled /></el-icon>
          <h4>上传简历</h4>
          <p>仅支持 .pdf，且文件大小不超过 5MB。</p>
        </div>

        <div v-if="uploading" class="upload-progress-box">
          <div class="progress-header">
            <span>上传进度</span>
            <strong>{{ uploadProgress }}%</strong>
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: `${uploadProgress}%` }"></div>
          </div>
        </div>

        <div class="document-status">
          <div v-for="resume in resumeItems" :key="resume.url" class="document-item" style="border: 1px solid #ff6767; background: #fffafa;">
            <div>
              <h4>{{ resume.name }}</h4>
              <p>上传日期：{{ resume.date }}</p>
            </div>
            <div style="display: flex; gap: 12px; align-items: center;">
              <a class="text-btn" :href="resume.url" target="_blank" rel="noreferrer">预览</a>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="bottom-action-bar">
      <button class="ghost-btn" style="width:160px; height: 44px; border-radius: 12px; border: none; font-weight: bold; color: #555; background: #f2f2f7;" @click="resetProfileForm">取消</button>
      <button class="primary-btn" style="width:160px; height: 44px; border-radius: 12px;" :disabled="saveDisabled" @click="saveProfile">保存</button>
    </div>

    <el-dialog v-model="cropDialogVisible" width="520px" title="Crop Avatar">
      <div class="crop-dialog-body">
        <img v-if="cropPreview" :src="cropPreview" alt="crop preview" class="crop-preview-image">
        <p class="crop-help">The image will be cropped to a square and stored in the database.</p>
      </div>
      <template #footer>
        <div class="crop-dialog-footer">
          <el-button @click="cancelCrop">Cancel</el-button>
          <el-button type="primary" class="crop-confirm-btn" @click="confirmCrop">Use This Photo</el-button>
        </div>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useStudentDashboard } from '@/composables/useStudentDashboard'
import api from '@/lib/api'
import { DEFAULT_STUDENT_AVATAR, cropImageToSquare, readFileAsDataUrl, resolveAvatarUrl } from '@/lib/avatar'

const userStore = useUserStore()
const { dashboard, fetchDashboard, text, completionPercent } = useStudentDashboard()

const profileForm = reactive({
  name: '',
  email: '',
  phone: '',
  department: '',
  major: '',
  grade: 'JUNIOR',
  studentNo: '',
  contactAddress: '',
  profileSummary: '',
  avatarUrl: '',
  removeAvatar: false
})
const initialProfile = ref('')
const errors = reactive({ name: false, studentNo: false, email: false, phone: false })
const avatarInputRef = ref(null)
const resumeInputRef = ref(null)
const cropDialogVisible = ref(false)
const cropSource = ref('')
const cropPreview = ref('')
const uploadProgress = ref(0)
const uploading = ref(false)

const hasCustomAvatar = computed(() => !!(profileForm.avatarUrl || dashboard.value.student?.avatarUrl || userStore.avatarUrl))
const avatarPreview = computed(() => resolveAvatarUrl(profileForm.avatarUrl || dashboard.value.student?.avatarUrl || userStore.avatarUrl, DEFAULT_STUDENT_AVATAR))
const phoneInvalid = computed(() => !!profileForm.phone && !/^\+?[0-9\-()\s]{7,20}$/.test(profileForm.phone))
const addressInvalid = computed(() => !!profileForm.contactAddress && profileForm.contactAddress.length > 255)
const changed = computed(() => JSON.stringify(profileForm) !== initialProfile.value)
const saveDisabled = computed(() => phoneInvalid.value || addressInvalid.value)
const resumeItems = computed(() => {
  const metadata = dashboard.value.student?.resumeMetadata || []
  if (metadata.length) {
    return metadata.map((item) => ({
      name: item.name || 'resume.pdf',
      url: item.url || '#',
      date: item.uploadedAt ? String(item.uploadedAt).replace('T', ' ').slice(0, 16) : '-'
    }))
  }
  return (dashboard.value.student?.resumeLinks || []).map((url) => ({ name: url.split('/').pop(), url, date: '-' }))
})

function resetErrors() {
  errors.name = false
  errors.studentNo = false
  errors.email = false
  errors.phone = false
}

function validateRequired() {
  resetErrors()
  errors.name = !profileForm.name.trim()
  errors.studentNo = !profileForm.studentNo.trim()
  errors.email = !profileForm.email.trim()
  errors.phone = !profileForm.phone.trim()
  return !(errors.name || errors.studentNo || errors.email || errors.phone)
}

function triggerAvatarUpload() {
  avatarInputRef.value?.click()
}

async function handleAvatarChange(event) {
  const file = event.target?.files?.[0]
  if (!file) return
  try {
    const dataUrl = await readFileAsDataUrl(file)
    cropSource.value = dataUrl
    cropPreview.value = await cropImageToSquare(dataUrl, 320)
    cropDialogVisible.value = true
  } catch {
    ElMessage.error('Failed to read the selected image.')
  } finally {
    if (event.target) event.target.value = ''
  }
}

function cancelCrop() {
  cropDialogVisible.value = false
  cropSource.value = ''
  cropPreview.value = ''
}

async function confirmCrop() {
  try {
    profileForm.avatarUrl = await cropImageToSquare(cropSource.value || cropPreview.value, 320)
    profileForm.removeAvatar = false
    userStore.setUserInfo({ ...userStore.$state, avatarUrl: profileForm.avatarUrl })
    cropDialogVisible.value = false
  } catch {
    ElMessage.error('Avatar crop failed.')
  }
}

function removeAvatar() {
  profileForm.avatarUrl = ''
  profileForm.removeAvatar = true
  userStore.setUserInfo({ ...userStore.$state, avatarUrl: '' })
}

function syncProfileForm() {
  profileForm.name = text(dashboard.value.student?.name) || userStore.username || ''
  profileForm.email = dashboard.value.student?.email || ''
  profileForm.phone = dashboard.value.student?.phone || ''
  profileForm.department = text(dashboard.value.student?.department) || ''
  profileForm.major = text(dashboard.value.student?.major) || ''
  profileForm.grade = dashboard.value.student?.grade || 'JUNIOR'
  profileForm.studentNo = dashboard.value.student?.studentNo || ''
  profileForm.contactAddress = dashboard.value.student?.contactAddress || ''
  profileForm.profileSummary = text(dashboard.value.student?.profileSummary) || ''
  profileForm.avatarUrl = dashboard.value.student?.avatarUrl || userStore.avatarUrl || ''
  profileForm.removeAvatar = false
  initialProfile.value = JSON.stringify(profileForm)
  resetErrors()
}

async function handleResumeFileChange(event) {
  const file = event.target?.files?.[0]
  if (!file) return
  if (!file.name.toLowerCase().endsWith('.pdf')) {
    ElMessage.error('仅支持上传 PDF 文件')
    event.target.value = ''
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('文件大小超过5MB限制')
    event.target.value = ''
    return
  }

  const formData = new FormData()
  formData.append('file', file)
  uploading.value = true
  uploadProgress.value = 0
  try {
    const response = await api.post('/auth/profile/resume', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress(progressEvent) {
        if (!progressEvent.total) return
        uploadProgress.value = Math.round((progressEvent.loaded / progressEvent.total) * 100)
      }
    })
    userStore.setUserInfo(response.data?.data || {})
    await fetchDashboard()
    syncProfileForm()
    ElMessage.success('简历上传成功')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '简历上传失败')
  } finally {
    uploading.value = false
    if (event.target) event.target.value = ''
  }
}

async function saveProfile() {
  if (!validateRequired()) return
  if (phoneInvalid.value || addressInvalid.value) return
  if (!changed.value) {
    ElMessage.warning('进行更改或取消')
    return
  }
  try {
    const response = await api.post('/auth/profile', {
      name: profileForm.name.trim(),
      studentNo: profileForm.studentNo.trim(),
      department: profileForm.department,
      major: profileForm.major,
      grade: profileForm.grade,
      contactAddress: profileForm.contactAddress,
      profileSummary: profileForm.profileSummary,
      avatarUrl: profileForm.removeAvatar ? null : profileForm.avatarUrl,
      removeAvatar: profileForm.removeAvatar,
      phone: profileForm.phone.trim(),
      email: profileForm.email.trim()
    })
    const data = response.data?.data || {}
    userStore.setUserInfo(data)
    ElMessage.success('信息已保存')
    await fetchDashboard()
    syncProfileForm()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Profile update failed.')
  }
}

function resetProfileForm() {
  syncProfileForm()
}

onMounted(async () => {
  await fetchDashboard()
  syncProfileForm()
})
</script>

<style scoped src="../../website_template/student_web/profile.css"></style>
<style scoped>
.bottom-action-bar {
  position: fixed;
  bottom: 0;
  left: 270px;
  right: 0;
  background: white;
  padding: 16px 30px;
  border-top: 1px solid #ececf2;
  display: flex;
  justify-content: flex-end;
  gap: 16px;
  z-index: 100;
  box-shadow: 0 -4px 12px rgba(0,0,0,0.02);
}

.photo-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.avatar-remove-btn:disabled,
.primary-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.crop-dialog-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.crop-preview-image {
  width: 320px;
  height: 320px;
  border-radius: 24px;
  object-fit: cover;
  border: 1px solid #ececf2;
}

.crop-help,
.field-error {
  margin: 6px 0 0;
  color: #e53935;
}

.upload-progress-box {
  margin-bottom: 18px;
}

.crop-dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  width: 100%;
}

.crop-confirm-btn {
  background: #ff6767 !important;
  border-color: #ff6767 !important;
  color: #fff !important;
}

@media (max-width: 900px) {
  .bottom-action-bar { left: 0; }
}
</style>
