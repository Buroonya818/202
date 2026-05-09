<template>
  <section>
    <section class="page-title">
      <h2>Profile</h2>
      <p>Complete the required profile fields before submitting project applications.</p>
    </section>

    <section class="profile-vertical-layout" style="display: flex; flex-direction: column; gap: 24px; padding-bottom: 100px;">
      <div class="profile-card main-profile-card">
        <div class="profile-card-top">
          <div class="avatar-container">
            <el-avatar v-if="!avatarPreview || avatarPreview.includes('image.png')" :size="100" class="text-avatar">
              {{ (profileForm.name || userStore.username || 'S').charAt(0).toUpperCase() }}
            </el-avatar>
            <img v-else :src="avatarPreview" alt="profile avatar" class="large-avatar">
          </div>
          <div class="profile-summary">
            <h3>{{ profileForm.name || userStore.username || 'Student User' }}</h3>
            <p>{{ text(profileForm.major) || 'Student Profile' }}</p>
            <span class="student-id">Student ID: {{ profileForm.studentNo || 'Not provided' }}</span>
          </div>
          <div class="photo-actions">
            <button class="secondary-btn" @click="triggerAvatarUpload">Edit Photo</button>
            <input ref="avatarInputRef" type="file" accept="image/*" style="display: none;" @change="handleAvatarChange">
          </div>
        </div>
        <div class="progress-section">
          <div class="progress-header">
            <span>Profile Completion</span>
            <strong>{{ fullProfileCompletionPercent(profileForm) }}%</strong>
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: `${fullProfileCompletionPercent(profileForm)}%` }"></div>
          </div>
        </div>
      </div>

      <div class="form-panel large-panel" style="width: 100%;">
        <div class="panel-header">
          <h3>Personal Details</h3>
        </div>
        <div class="form-grid-inner">
          <div class="form-group">
            <label>Full Name *</label>
            <input v-model="profileForm.name" type="text">
            <p v-if="errors.name" class="field-error">This field is required.</p>
          </div>
          <div class="form-group">
            <label>Student ID *</label>
            <input v-model="profileForm.studentNo" type="text">
            <p v-if="errors.studentNo" class="field-error">This field is required.</p>
          </div>
          <div class="form-group">
            <label>Email *</label>
            <input v-model="profileForm.email" type="email">
            <p v-if="errors.email" class="field-error">This field is required.</p>
            <p v-else-if="emailInvalid" class="field-error">Enter a valid email address.</p>
          </div>
          <div class="form-group">
            <label>Phone *</label>
            <input v-model="profileForm.phone" type="text">
            <p v-if="errors.phone" class="field-error">This field is required.</p>
            <p v-else-if="phoneInvalid" class="field-error">Enter a valid phone number.</p>
          </div>
          <div class="form-group">
            <label>Contact Address</label>
            <input v-model="profileForm.contactAddress" type="text">
            <p v-if="addressInvalid" class="field-error">Contact address must be at most 255 characters.</p>
          </div>
          <div class="form-group">
            <label>Department *</label>
            <input v-model="profileForm.department" type="text">
            <p v-if="errors.department" class="field-error">This field is required.</p>
          </div>
          <div class="form-group">
            <label>Major *</label>
            <input v-model="profileForm.major" type="text">
            <p v-if="errors.major" class="field-error">This field is required.</p>
          </div>
          <div class="form-group">
            <label>Grade *</label>
            <select v-model="profileForm.grade">
              <option value="" disabled>Select grade</option>
              <option value="FRESHMAN">Year 1</option>
              <option value="SOPHOMORE">Year 2</option>
              <option value="JUNIOR">Year 3</option>
              <option value="SENIOR">Year 4</option>
              <option value="GRADUATE">Graduate</option>
            </select>
            <p v-if="errors.grade" class="field-error">This field is required.</p>
          </div>
        </div>
      </div>

      <div class="form-panel large-panel" style="width: 100%;">
        <div class="panel-header">
          <h3>Profile Summary</h3>
        </div>
        <div class="form-group full-width">
          <label>Personal Statement</label>
          <textarea v-model="profileForm.profileSummary" rows="6" placeholder="Briefly describe your strengths and project interests"></textarea>
        </div>
        <div class="form-group full-width" style="margin-top: 20px;">
          <label>Skills & Expertise (Max 10)</label>
          <div class="skills-editor">
            <div class="skills-list">
              <el-tag
                v-for="skill in profileForm.skills"
                :key="skill"
                closable
                @close="removeSkill(skill)"
                class="skill-tag"
              >
                {{ skill }}
              </el-tag>
            </div>
            <div class="skill-input-row" style="display: flex; gap: 10px; margin-top: 10px;">
              <el-input
                v-model="newSkill"
                placeholder="Add a skill"
                @keyup.enter="addSkill"
                :disabled="profileForm.skills.length >= 10"
              />
              <el-button type="primary" @click="addSkill" :disabled="profileForm.skills.length >= 10">Add</el-button>
            </div>
          </div>
        </div>
      </div>

      <div class="form-panel" style="width: 100%;">
        <div class="panel-header">
          <div style="display: flex; justify-content: space-between; align-items: center; width: 100%;">
            <h3>Resume Library</h3>
            <span style="color: #8c90a8; font-size: 13px;">Uploaded {{ resumeItems.length }} / 5 resumes</span>
          </div>
        </div>

        <input ref="resumeInputRef" type="file" accept="application/pdf,.pdf" style="display: none;" @change="handleResumeFileChange">
        <div
          class="upload-box"
          :class="{ 'disabled': resumeItems.length >= 5 }"
          style="cursor: pointer; margin-bottom: 20px;"
          @click="resumeItems.length < 5 && resumeInputRef?.click()"
        >
          <el-icon size="28"><UploadFilled /></el-icon>
          <h4>Upload Resume</h4>
          <p v-if="resumeItems.length < 5">PDF only. Maximum file size is 5 MB.</p>
          <p v-else style="color: #ff6767;">Upload limit reached. Maximum 5 resumes.</p>
        </div>

        <div v-if="uploading" class="upload-progress-box">
          <div class="progress-header">
            <span>Upload Progress</span>
            <strong>{{ uploadProgress }}%</strong>
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: `${uploadProgress}%` }"></div>
          </div>
        </div>

        <div class="document-status">
          <div v-for="resume in resumeItems" :key="resume.id" class="document-item" :style="resume.isDefault ? 'border: 1px solid #3b82f6; background: #f0f7ff;' : 'border: 1px solid #ececf2;'">
            <div style="flex: 1;">
              <div style="display: flex; align-items: center; gap: 8px;">
                <h4>{{ resume.name }}</h4>
                <el-tag v-if="resume.isDefault" size="small" type="primary">Default</el-tag>
              </div>
              <p>Uploaded: {{ resume.date }}</p>
            </div>
            <div style="display: flex; gap: 12px; align-items: center;">
              <a class="text-btn" :href="resume.url" target="_blank" rel="noreferrer">Preview</a>
              <button v-if="!resume.isDefault" class="text-btn action-link" @click="setResumeDefault(resume.id)">Make Default</button>
              <button class="text-btn delete-link" style="color: #ef4444;" @click="deleteResume(resume.id)">Delete</button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="bottom-action-bar">
      <button class="ghost-btn" style="width:160px; height: 44px; border-radius: 12px; border: none; font-weight: bold; color: #555; background: #f2f2f7;" @click="resetProfileForm">Cancel</button>
      <button class="primary-btn" style="width:160px; height: 44px; border-radius: 12px;" :disabled="saveDisabled" @click="saveProfile">Save</button>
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
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { onBeforeRouteLeave, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useStudentDashboard } from '@/composables/useStudentDashboard'
import api from '@/lib/api'
import { DEFAULT_STUDENT_AVATAR, cropImageToSquare, readFileAsDataUrl, resolveAvatarUrl } from '@/lib/avatar'
import {
  shouldDisableProfileSave,
  shouldSyncProfileFormAfterDocumentMutation,
  shouldWarnBeforeLeavingProfile
} from './studentProfileFormState'

const router = useRouter()
const userStore = useUserStore()
const { dashboard, fetchDashboard, text, fullProfileCompletionPercent } = useStudentDashboard()

const profileForm = reactive({
  name: '',
  email: '',
  phone: '',
  department: '',
  major: '',
  grade: '',
  studentNo: '',
  contactAddress: '',
  profileSummary: '',
  skills: [],
  avatarUrl: '',
  removeAvatar: false
})
const initialProfile = ref('')
const errors = reactive({ name: false, studentNo: false, email: false, phone: false, department: false, major: false, grade: false })
const avatarInputRef = ref(null)
const resumeInputRef = ref(null)
const cropDialogVisible = ref(false)
const cropSource = ref('')
const cropPreview = ref('')
const uploadProgress = ref(0)
const uploading = ref(false)
const saving = ref(false)
const newSkill = ref('')

const hasCustomAvatar = computed(() => !!(profileForm.avatarUrl || dashboard.value.student?.avatarUrl || userStore.avatarUrl))
const avatarPreview = computed(() => resolveAvatarUrl(profileForm.avatarUrl || dashboard.value.student?.avatarUrl || userStore.avatarUrl, DEFAULT_STUDENT_AVATAR))
const phoneInvalid = computed(() => !!profileForm.phone && !/^\+?[0-9\-()\s]{7,20}$/.test(profileForm.phone))
const emailInvalid = computed(() => !!profileForm.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(profileForm.email))
const addressInvalid = computed(() => !!profileForm.contactAddress && profileForm.contactAddress.length > 255)
const changed = computed(() => JSON.stringify(profileForm) !== initialProfile.value)
const saveDisabled = computed(() => shouldDisableProfileSave({ saving: saving.value }))
const shouldWarnBeforeLeaving = computed(() => shouldWarnBeforeLeavingProfile(profileForm, initialProfile.value))

function resetErrors() {
  errors.name = false
  errors.studentNo = false
  errors.email = false
  errors.phone = false
  errors.department = false
  errors.major = false
  errors.grade = false
}

function validateRequired() {
  resetErrors()
  errors.name = !profileForm.name.trim()
  errors.studentNo = !profileForm.studentNo.trim()
  errors.email = !profileForm.email.trim()
  errors.phone = !profileForm.phone.trim()
  errors.department = !profileForm.department.trim()
  errors.major = !profileForm.major.trim()
  errors.grade = !profileForm.grade
  return !(errors.name || errors.studentNo || errors.email || errors.phone || errors.department || errors.major || errors.grade)
}

function addSkill() {
  const val = newSkill.value.trim()
  if (val && !profileForm.skills.includes(val) && profileForm.skills.length < 10) {
    profileForm.skills.push(val)
    newSkill.value = ''
  }
}

function removeSkill(tag) {
  profileForm.skills = profileForm.skills.filter(s => s !== tag)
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
  const hadUnsavedProfileChanges = shouldWarnBeforeLeaving.value
  try {
    const croppedDataUrl = await cropImageToSquare(cropSource.value || cropPreview.value, 320)
    const responseBlob = await fetch(croppedDataUrl)
    const blob = await responseBlob.blob()
    const file = new File([blob], 'avatar.jpg', { type: 'image/jpeg' })

    const formData = new FormData()
    formData.append('file', file)

    const response = await api.post('/auth/profile/avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    const data = response.data?.data || {}
    userStore.setUserInfo(data)
    profileForm.avatarUrl = data.avatarUrl
    profileForm.removeAvatar = false
    if (!hadUnsavedProfileChanges) {
      markCurrentProfileAsSaved()
    }
    cropDialogVisible.value = false
    ElMessage.success('Avatar updated successfully.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Avatar upload failed.')
  }
}

async function setResumeDefault(resumeId) {
  try {
    const response = await api.post(`/auth/profile/resumes/${resumeId}/default`)
    userStore.setUserInfo(response.data?.data || {})
    await fetchDashboard()
    syncProfileFormAfterDocumentMutation()
    ElMessage.success('Default resume updated.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to set default resume.')
  }
}

async function deleteResume(resumeId) {
  try {
    const response = await api.delete(`/auth/profile/resumes/${resumeId}`)
    userStore.setUserInfo(response.data?.data || {})
    await fetchDashboard()
    syncProfileFormAfterDocumentMutation()
    ElMessage.success('Resume deleted.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to delete resume.')
  }
}

const resumeItems = computed(() => {
  const metadata = dashboard.value.student?.resumeMetadata || []
  return metadata.map((item) => ({
    id: item.resumeId,
    name: item.name || 'resume.pdf',
    url: item.url || '#',
    date: item.uploadedAt ? String(item.uploadedAt).replace('T', ' ').slice(0, 16) : '-',
    isDefault: !!item.isDefault
  }))
})

function syncProfileForm() {
  const student = dashboard.value.student || {}
  profileForm.name = text(student.name) || userStore.name || ''
  profileForm.email = student.email || ''
  profileForm.phone = student.phone || ''
  profileForm.department = (text(student.department) === 'UNASSIGNED' ? '' : text(student.department)) || ''
  profileForm.major = text(student.major) || ''
  profileForm.grade = student.grade || ''
  profileForm.studentNo = student.studentNo || ''
  profileForm.contactAddress = student.contactAddress || ''
  profileForm.profileSummary = text(student.profileSummary) || ''
  profileForm.skills = Array.isArray(student.skills) ? [...student.skills] : []
  profileForm.avatarUrl = student.avatarUrl || userStore.avatarUrl || ''
  profileForm.removeAvatar = false
  initialProfile.value = JSON.stringify(profileForm)
  resetErrors()
}

function syncProfileFormAfterDocumentMutation() {
  if (shouldSyncProfileFormAfterDocumentMutation(profileForm, initialProfile.value)) {
    syncProfileForm()
  }
}

function markCurrentProfileAsSaved() {
  initialProfile.value = JSON.stringify(profileForm)
}

async function handleResumeFileChange(event) {
  const file = event.target?.files?.[0]
  if (!file) return
  if (resumeItems.value.length >= 5) {
    ElMessage.warning('Maximum 5 resumes allowed.')
    event.target.value = ''
    return
  }
  if (!file.name.toLowerCase().endsWith('.pdf')) {
    ElMessage.error('Only PDF files are supported.')
    event.target.value = ''
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('File size must be 5 MB or less.')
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
    syncProfileFormAfterDocumentMutation()
    ElMessage.success('Resume uploaded successfully.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Resume upload failed.')
  } finally {
    uploading.value = false
    if (event.target) event.target.value = ''
  }
}

async function saveProfile() {
  if (saving.value) return
  if (!validateRequired()) {
    ElMessage.warning('Please complete all required profile fields.')
    return
  }
  if (phoneInvalid.value) {
    ElMessage.warning('Please enter a valid phone number.')
    return
  }
  if (emailInvalid.value) {
    ElMessage.warning('Please enter a valid email address.')
    return
  }
  if (addressInvalid.value) {
    ElMessage.warning('Contact address must be at most 255 characters.')
    return
  }
  if (!changed.value) {
    ElMessage.warning('No changes detected.')
    return
  }
  saving.value = true
  try {
    const response = await api.post('/auth/profile', {
      name: profileForm.name.trim(),
      studentNo: profileForm.studentNo.trim(),
      department: profileForm.department,
      major: profileForm.major,
      grade: profileForm.grade,
      contactAddress: profileForm.contactAddress,
      profileSummary: profileForm.profileSummary,
      skills: profileForm.skills,
      avatarUrl: profileForm.removeAvatar ? null : profileForm.avatarUrl,
      removeAvatar: profileForm.removeAvatar,
      phone: profileForm.phone.trim(),
      email: profileForm.email.trim()
    })
    const data = response.data?.data || {}
    userStore.setUserInfo(data)
    ElMessage.success('Profile saved successfully.')
    await fetchDashboard()
    syncProfileForm()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Profile update failed.')
  } finally {
    saving.value = false
  }
}

function resetProfileForm() {
  router.push('/student/dashboard')
}

function handleBeforeUnload(event) {
  if (!shouldWarnBeforeLeaving.value) {
    return
  }
  event.preventDefault()
  event.returnValue = ''
}

onBeforeRouteLeave(async () => {
  if (!shouldWarnBeforeLeaving.value) {
    return true
  }

  try {
    await ElMessageBox.confirm(
      'You have unsaved profile changes. Leave this page and discard them?',
      'Unsaved Changes',
      {
        confirmButtonText: 'Leave',
        cancelButtonText: 'Stay',
        type: 'warning'
      }
    )
    return true
  } catch {
    return false
  }
})

onMounted(async () => {
  window.addEventListener('beforeunload', handleBeforeUnload)
  await fetchDashboard()
  syncProfileForm()
})

onBeforeUnmount(() => {
  window.removeEventListener('beforeunload', handleBeforeUnload)
})
</script>

<style scoped src="../../../../website_template/student_web/profile.css"></style>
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

.avatar-container {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f8fafc;
  border: 2px solid #ececf2;
}

.text-avatar {
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: white;
  font-size: 40px;
  font-weight: bold;
}

.large-avatar {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.document-item .action-link,
.document-item .delete-link {
  background: none;
  border: none;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  padding: 0;
}

.document-item .action-link {
  color: #3b82f6;
}

.upload-box.disabled {
  background: #f8fafc;
  border-color: #e2e8f0;
  cursor: not-allowed !important;
}

@media (max-width: 900px) {
  .bottom-action-bar { left: 0; }
}
</style>
