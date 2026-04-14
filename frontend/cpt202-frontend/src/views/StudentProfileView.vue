<template>
  <section>
    <section class="page-title">
      <h2>Profile</h2>
      <p>Complete your personal and academic profile to improve project matching and application readiness.</p>
    </section>

    <section class="profile-vertical-layout" style="display: flex; flex-direction: column; gap: 24px; padding-bottom: 80px;">
      <div class="profile-card main-profile-card">
        <div class="profile-card-top">
          <img :src="avatarPreview" alt="profile avatar" class="large-avatar">
          <div class="profile-summary">
            <h3>{{ profileForm.name || userStore.username || 'Student User' }}</h3>
            <p>{{ text(dashboard.student?.major) || 'Student Profile' }}</p>
            <span class="student-id">Student ID: {{ dashboard.student?.studentId || '-' }}</span>
          </div>
          <div class="photo-actions">
            <button class="secondary-btn" @click="triggerAvatarUpload">Edit Photo</button>
            <button class="ghost-btn avatar-remove-btn" :disabled="!hasCustomAvatar" @click="removeAvatar">Delete</button>
            <input ref="avatarInputRef" type="file" accept="image/*" style="display: none;" @change="handleAvatarChange">
          </div>
        </div>
        <div class="progress-section">
          <div class="progress-header">
            <span>Profile Completion</span>
            <strong>{{ completionPercent() }}%</strong>
          </div>
          <div class="progress-bar">
            <div class="progress-fill" :style="{ width: `${completionPercent()}%` }"></div>
          </div>
        </div>
      </div>

      <div class="form-panel large-panel" style="width: 100%;">
        <div class="panel-header">
          <h3>Basic Information</h3>
        </div>
        <div class="form-grid-inner">
          <div class="form-group">
            <label>Full Name</label>
            <input v-model="profileForm.name" type="text">
          </div>
          <div class="form-group">
            <label>Email</label>
            <input v-model="profileForm.email" type="email">
          </div>
          <div class="form-group">
            <label>Phone</label>
            <input v-model="profileForm.phone" type="text">
          </div>
          <div class="form-group">
            <label>Department</label>
            <input v-model="profileForm.department" type="text">
          </div>
          <div class="form-group">
            <label>Major</label>
            <input v-model="profileForm.major" type="text">
          </div>
          <div class="form-group">
            <label>Grade</label>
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
          <h3>Skills & Interests</h3>
        </div>
        <div class="tag-section">
          <span v-for="skill in displayList(dashboard.student?.skills)" :key="skill" class="tag">{{ skill }}</span>
        </div>
        <div class="form-group full-width">
          <label>Personal Statement</label>
          <textarea v-model="profileForm.profileSummary" rows="6" placeholder="Write a short profile summary..."></textarea>
        </div>
      </div>

      <div class="form-panel" style="width: 100%;">
        <div class="panel-header">
          <div style="display: flex; justify-content: space-between; align-items: center; width: 100%;">
            <h3>Resume Management</h3>
            <span style="color: #8c90a8; font-size: 13px;">{{ mockResumes.length }} / 5 uploaded</span>
          </div>
        </div>

        <div class="upload-box" style="cursor: pointer; margin-bottom: 20px;" @click="simulateResumeUpload" :style="{ opacity: mockResumes.length >= 5 ? '0.5' : '1', pointerEvents: mockResumes.length >= 5 ? 'none' : 'auto' }">
          <el-icon size="28"><UploadFilled /></el-icon>
          <h4>Upload New Resume</h4>
          <p v-if="mockResumes.length >= 5">Upload limit reached (5/5). Please delete an existing file first.</p>
          <p v-else>Click to simulate uploading a new PDF resume.</p>
        </div>

        <div class="document-status">
          <div v-for="resume in mockResumes" :key="resume.id" class="document-item" :style="{ border: resume.isPrimary ? '1px solid #ff6767' : '', background: resume.isPrimary ? '#fffafa' : '#fff' }">
            <div>
              <h4 style="display: flex; align-items: center; gap: 8px;">
                {{ resume.name }}
                <span v-if="resume.isPrimary" style="font-size: 11px; padding: 2px 6px; background: #ff6767; color: white; border-radius: 4px; line-height: 1.2;">Primary</span>
              </h4>
              <p>Uploaded on: {{ resume.date }}</p>
            </div>
            <div style="display: flex; gap: 12px; align-items: center;">
              <button class="text-btn" @click="ElMessage.info('Opening preview...')">Preview</button>
              <button v-if="!resume.isPrimary" class="text-btn" style="color: #ff6767;" @click="setPrimaryResume(resume.id)">Set Primary</button>
              <button class="text-btn danger-btn" style="color: #d93a3a;" @click="deleteResume(resume.id)">Delete</button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="bottom-action-bar">
      <button class="ghost-btn" style="width:160px; height: 44px; border-radius: 12px; border: none; font-weight: bold; color: #555; background: #f2f2f7;" @click="resetProfileForm">Cancel</button>
      <button class="primary-btn" style="width:160px; height: 44px; border-radius: 12px;" @click="saveProfile">Save Changes</button>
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
const { dashboard, fetchDashboard, text, displayList, completionPercent } = useStudentDashboard()

const profileForm = reactive({
  name: '',
  email: '',
  phone: '',
  department: '',
  major: '',
  grade: 'JUNIOR',
  profileSummary: '',
  avatarUrl: '',
  removeAvatar: false
})

const avatarInputRef = ref(null)
const cropDialogVisible = ref(false)
const cropSource = ref('')
const cropPreview = ref('')
const mockResumes = ref([
  { id: 1, name: 'SWE_Intern_Resume_2025.pdf', date: '2025-10-01', isPrimary: true },
  { id: 2, name: 'Research_CV_V2.pdf', date: '2025-10-15', isPrimary: false }
])

const hasCustomAvatar = computed(() => !!(profileForm.avatarUrl || dashboard.value.student?.avatarUrl || userStore.avatarUrl))
const avatarPreview = computed(() => resolveAvatarUrl(profileForm.avatarUrl || dashboard.value.student?.avatarUrl || userStore.avatarUrl, DEFAULT_STUDENT_AVATAR))

function simulateResumeUpload() {
  if (mockResumes.value.length >= 5) return
  mockResumes.value.push({
    id: Date.now(),
    name: `New_Resume_${Math.floor(Math.random() * 1000)}.pdf`,
    date: new Date().toISOString().split('T')[0],
    isPrimary: mockResumes.value.length === 0
  })
}

function deleteResume(id) {
  mockResumes.value = mockResumes.value.filter((r) => r.id !== id)
}

function setPrimaryResume(id) {
  mockResumes.value.forEach((r) => {
    r.isPrimary = r.id === id
  })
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
    if (event.target) {
      event.target.value = ''
    }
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
  profileForm.profileSummary = text(dashboard.value.student?.profileSummary) || ''
  profileForm.avatarUrl = dashboard.value.student?.avatarUrl || userStore.avatarUrl || ''
  profileForm.removeAvatar = false
}

async function saveProfile() {
  try {
    const response = await api.post('/auth/profile', {
      name: profileForm.name,
      department: profileForm.department,
      major: profileForm.major,
      grade: profileForm.grade,
      profileSummary: profileForm.profileSummary,
      avatarUrl: profileForm.removeAvatar ? null : profileForm.avatarUrl,
      removeAvatar: profileForm.removeAvatar,
      phone: profileForm.phone,
      email: profileForm.email
    })
    const data = response.data?.data || {}
    userStore.setUserInfo(data)
    ElMessage.success(response.data?.message || 'Profile updated.')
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

.avatar-remove-btn:disabled {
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

.crop-help {
  margin: 0;
  color: #8c90a8;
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
