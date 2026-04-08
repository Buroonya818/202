<template>
  <section>
    <section class="page-title">
      <h2>Profile</h2>
      <p>Complete your personal and academic profile to improve project matching and application readiness.</p>
    </section>

    <section class="profile-overview">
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
          <p>Complete your CV and research interests to reach 100%.</p>
        </div>
      </div>

      <div class="profile-card side-summary-card">
        <h3>Quick Summary</h3>
        <div class="summary-list">
          <div class="summary-item">
            <span>Applications Submitted</span>
            <strong>{{ dashboard.summary?.activeApplicationCount || 0 }}</strong>
          </div>
          <div class="summary-item">
            <span>Saved Projects</span>
            <strong>{{ (dashboard.projects || []).filter((item) => !item.application).length }}</strong>
          </div>
          <div class="summary-item">
            <span>Interviews</span>
            <strong>{{ (dashboard.applications || []).filter((item) => item.interviewSlots?.length).length }}</strong>
          </div>
          <div class="summary-item">
            <span>CV Status</span>
            <strong>{{ displayList(dashboard.student?.resumeLinks).length ? 'Uploaded' : 'Missing' }}</strong>
          </div>
        </div>
      </div>
    </section>

    <section class="form-grid">
      <div class="form-panel large-panel">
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

      <div class="form-panel">
        <div class="panel-header">
          <h3>Documents</h3>
        </div>

        <div class="upload-box">
          <el-icon size="28"><UploadFilled /></el-icon>
          <h4>Upload CV / Resume</h4>
          <p>Current links are managed by the backend seed data.</p>
          <button class="primary-btn" @click="router.push('/student/settings')">Manage Documents</button>
        </div>

        <div class="document-status">
          <div v-for="resume in displayList(dashboard.student?.resumeLinks)" :key="resume" class="document-item">
            <div>
              <h4>{{ resume }}</h4>
              <p>Available in current profile</p>
            </div>
            <button class="text-btn">View</button>
          </div>
        </div>
      </div>
    </section>

    <section class="bottom-grid">
      <div class="form-panel large-panel">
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

      <div class="form-panel">
        <div class="panel-header">
          <h3>Actions</h3>
        </div>

        <div class="action-list">
          <button class="primary-btn full-btn" @click="saveProfile">Save Changes</button>
          <button class="secondary-btn full-btn" @click="fetchDashboard">Refresh Profile</button>
          <button class="ghost-btn full-btn" @click="resetProfileForm">Cancel</button>
        </div>

        <div class="tips-box">
          <h4>Profile Tips</h4>
          <p>Profiles with clear summary, department, major, and CV links are more likely to match better projects.</p>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive } from 'vue'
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
