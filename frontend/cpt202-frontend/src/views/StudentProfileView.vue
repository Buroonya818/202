<template>
  <section>
    <section class="page-title">
      <h2>Profile</h2>
      <p>Complete your personal and academic profile to improve project matching and application readiness.</p>
    </section>

    <section class="profile-vertical-layout" style="display: flex; flex-direction: column; gap: 24px; padding-bottom: 80px;">
      <div class="profile-card main-profile-card">
        <div class="profile-card-top">
          <img :src="avatarImage" alt="profile avatar" class="large-avatar">
          <div class="profile-summary">
            <h3>{{ profileForm.name || userStore.username || 'Student User' }}</h3>
            <p>{{ text(dashboard.student?.major) || 'Student Profile' }}</p>
            <span class="student-id">Student ID: {{ dashboard.student?.studentId || '-' }}</span>
          </div>
          <button class="secondary-btn" @click="profileForm.avatarUrl = avatarImage">Edit Photo</button>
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
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useStudentDashboard } from '@/composables/useStudentDashboard'
import api from '@/lib/api'
import avatarImage from '../../website_template/student_web/image.png'

const router = useRouter()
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
  avatarUrl: ''
})

const mockResumes = ref([
  { id: 1, name: 'SWE_Intern_Resume_2025.pdf', date: '2025-10-01', isPrimary: true },
  { id: 2, name: 'Research_CV_V2.pdf', date: '2025-10-15', isPrimary: false }
])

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

function syncProfileForm() {
  profileForm.name = text(dashboard.value.student?.name) || userStore.username || ''
  profileForm.email = ''
  profileForm.phone = ''
  profileForm.department = text(dashboard.value.student?.department) || ''
  profileForm.major = text(dashboard.value.student?.major) || ''
  profileForm.grade = dashboard.value.student?.grade || 'JUNIOR'
  profileForm.profileSummary = text(dashboard.value.student?.profileSummary) || ''
  profileForm.avatarUrl = dashboard.value.student?.avatarUrl || avatarImage
}

async function saveProfile() {
  try {
    const response = await api.post('/auth/profile', {
      name: profileForm.name,
      department: profileForm.department,
      major: profileForm.major,
      grade: profileForm.grade,
      profileSummary: profileForm.profileSummary,
      avatarUrl: profileForm.avatarUrl,
      phone: profileForm.phone,
      email: profileForm.email
    })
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
@media (max-width: 900px) {
  .bottom-action-bar { left: 0; }
}
</style>
