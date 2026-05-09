<template>
  <section class="page-wrap">
    <section class="panel profile-panel">
      <div class="panel-head">
        <div>
          <p class="eyebrow">Teacher Profile</p>
          <h2>Profile</h2>
          <p class="muted">Edit your teacher profile without mixing language preferences into the same page.</p>
        </div>
      </div>

      <div class="profile-card">
        <img :src="avatarPreview" alt="teacher avatar" class="teacher-avatar">
        <div class="profile-copy">
          <h3>{{ profile.name || userStore.name || userStore.username || 'Teacher' }}</h3>
          <p>{{ profile.department || 'Department not set' }}</p>
        </div>
        <div class="avatar-actions">
          <el-button @click="triggerAvatarUpload">Edit Photo</el-button>
          <el-button :disabled="!hasCustomAvatar" @click="removeAvatar">Delete Photo</el-button>
          <input ref="avatarInputRef" type="file" accept="image/*" style="display: none;" @change="handleAvatarChange">
        </div>
      </div>

      <div class="form-grid">
        <div class="form-group">
          <label>Full Name *</label>
          <input v-model="profile.name" type="text">
          <p v-if="errors.name" class="field-error">This field is required.</p>
        </div>
        <div class="form-group">
          <label>Department *</label>
          <input v-model="profile.department" type="text">
          <p v-if="errors.department" class="field-error">This field is required.</p>
        </div>
        <div class="form-group">
          <label>Email *</label>
          <input v-model="profile.email" type="email">
          <p v-if="errors.email" class="field-error">This field is required.</p>
          <p v-else-if="emailInvalid" class="field-error">Enter a valid email address.</p>
        </div>
        <div class="form-group">
          <label>Phone</label>
          <input v-model="profile.phone" type="text">
          <p v-if="phoneInvalid" class="field-error">Enter a valid phone number.</p>
        </div>
        <div class="form-group form-group-full">
          <label>Profile Summary</label>
          <textarea v-model="profile.profileSummary" rows="5"></textarea>
        </div>
      </div>

      <div class="action-row">
        <el-button type="primary" @click="save">Save Profile</el-button>
      </div>
    </section>

    <el-dialog v-model="cropDialogVisible" width="520px" title="Crop Avatar">
      <div class="crop-dialog-body">
        <img v-if="cropPreview" :src="cropPreview" alt="crop preview" class="crop-preview-image">
        <p class="muted">The image will be cropped to a square and uploaded as your profile photo.</p>
      </div>
      <template #footer>
        <el-button @click="cancelCrop">Cancel</el-button>
        <el-button type="primary" @click="confirmCrop">Use This Photo</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useUserStore } from '@/stores/user'
import { DEFAULT_TEACHER_AVATAR, cropImageToSquare, readFileAsDataUrl, resolveAvatarUrl } from '@/lib/avatar'

const userStore = useUserStore()
const avatarInputRef = ref(null)
const cropDialogVisible = ref(false)
const cropSource = ref('')
const cropPreview = ref('')
const initialProfile = ref('')
const errors = reactive({ name: false, department: false, email: false })
const changed = computed(() => JSON.stringify(profile) !== initialProfile.value)
const profile = reactive({
  name: '',
  department: '',
  email: '',
  phone: '',
  profileSummary: '',
  preferredLanguage: 'ENGLISH',
  avatarUrl: '',
  removeAvatar: false
})

const hasCustomAvatar = computed(() => !!profile.avatarUrl)
const avatarPreview = computed(() => resolveAvatarUrl(profile.avatarUrl || userStore.avatarUrl, DEFAULT_TEACHER_AVATAR))
const emailInvalid = computed(() => !!profile.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(profile.email))
const phoneInvalid = computed(() => !!profile.phone && !/^\+?[0-9\-()\s]{7,20}$/.test(profile.phone))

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
    const croppedDataUrl = await cropImageToSquare(cropSource.value || cropPreview.value, 320)
    const responseBlob = await fetch(croppedDataUrl)
    const blob = await responseBlob.blob()
    const file = new File([blob], 'avatar.jpg', { type: 'image/jpeg' })
    const formData = new FormData()
    formData.append('file', file)

    const response = await api.post('/auth/profile/avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    const info = response.data?.data || {}
    userStore.setUserInfo(info)
    localStorage.setItem('user-info', JSON.stringify(info))
    profile.avatarUrl = info.avatarUrl || ''
    profile.removeAvatar = false
    cropDialogVisible.value = false
    ElMessage.success('Profile photo uploaded.')
  } catch {
    ElMessage.error('Avatar upload failed.')
  }
}

function removeAvatar() {
  profile.avatarUrl = ''
  profile.removeAvatar = true
  ElMessage.info('Photo removed. Click Save Profile to apply changes.')
}

async function load() {
  const response = await api.get('/auth/me')
  const info = response.data?.data || {}

  profile.name = info.name || ''
  profile.department = (info.department === 'UNASSIGNED' ? '' : info.department) || ''
  profile.email = info.email || ''
  profile.phone = info.phone || ''
  profile.profileSummary = info.profileSummary || ''
  profile.preferredLanguage = info.preferredLanguage || 'ENGLISH'
  profile.avatarUrl = info.avatarUrl || ''
  profile.removeAvatar = false

  userStore.setUserInfo(info)
  localStorage.setItem('user-info', JSON.stringify(info))
  initialProfile.value = JSON.stringify(profile)
  resetErrors()
}

function resetErrors() {
  errors.name = false
  errors.department = false
  errors.email = false
}

function validateRequired() {
  resetErrors()
  errors.name = !profile.name.trim()
  errors.department = !profile.department.trim()
  errors.email = !profile.email.trim()
  return !(errors.name || errors.department || errors.email)
}

async function save() {
  if (!validateRequired()) {
    ElMessage.warning('Please complete all required profile fields.')
    return
  }

  if (emailInvalid.value) {
    ElMessage.warning('Please enter a valid email address.')
    return
  }
  if (phoneInvalid.value) {
    ElMessage.warning('Please enter a valid phone number.')
    return
  }

  if (!changed.value) {
    ElMessage.warning('No changes detected.')
    return
  }

  try {
    await api.post('/auth/profile', {
      name: profile.name.trim(),
      department: profile.department.trim(),
      email: profile.email.trim(),
      phone: profile.phone?.trim() ?? null,
      profileSummary: profile.profileSummary?.trim() || null,
      preferredLanguage: profile.preferredLanguage,
      avatarUrl: profile.removeAvatar ? null : profile.avatarUrl,
      removeAvatar: profile.removeAvatar
    })

    await load()

    ElMessage.success('Teacher profile saved.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to save profile.')
  }
}

onMounted(load)
</script>

<style scoped>
.page-wrap {
  display: grid;
  gap: 18px;
}

.panel {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 22px;
}

.panel-head {
  margin-bottom: 18px;
}

.eyebrow {
  margin: 0 0 8px;
  color: #c98a4b;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

h2,
h3,
p {
  margin: 0;
}

.muted {
  color: #7d8198;
}

.profile-card {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 18px;
  border-radius: 18px;
  background: #fffaf6;
  margin-bottom: 18px;
}

.teacher-avatar {
  width: 88px;
  height: 88px;
  border-radius: 50%;
  object-fit: cover;
}

.profile-copy {
  flex: 1;
  display: grid;
  gap: 6px;
}

.avatar-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.form-grid {
  display: grid;
  gap: 14px;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: #52576d;
}

.form-group-full {
  grid-column: 1 / -1;
}

select,
input,
textarea {
  border: 1px solid #e6e7f0;
  border-radius: 14px;
  padding: 12px 14px;
  font: inherit;
}

.action-row {
  margin-top: 18px;
}

.field-error {
  margin: 6px 0 0;
  color: #e53935;
  font-size: 13px;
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

@media (max-width: 720px) {
  .profile-card {
    flex-direction: column;
    align-items: flex-start;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
