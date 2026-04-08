<template>
  <section>
    <section class="page-title">
      <h2>Settings</h2>
      <p>Manage your portal preferences and account security settings.</p>
    </section>

    <section class="settings-grid">
      <div class="settings-panel large-panel">
        <div class="panel-header">
          <h3>General Settings</h3>
        </div>

        <div class="form-grid">
          <div class="form-group">
            <label>Preferred Language</label>
            <select v-model="settings.preferredLanguage">
              <option value="ENGLISH">English</option>
              <option value="CHINESE">中文</option>
            </select>
          </div>

          <div class="form-group">
            <label>Time Zone</label>
            <select v-model="settings.timezone">
              <option>Asia/Shanghai</option>
              <option>Asia/Singapore</option>
              <option>Europe/Amsterdam</option>
            </select>
          </div>

          <div class="form-group full-width">
            <label>Theme</label>
            <select v-model="settings.theme">
              <option>Light</option>
              <option>System Default</option>
            </select>
          </div>
        </div>

        <div class="action-row">
          <button class="primary-btn" @click="saveSettings">Save Preferences</button>
        </div>
      </div>

      <div class="settings-panel quick-info-panel">
        <div class="panel-header">
          <h3>Quick Info</h3>
        </div>

        <div class="quick-info-grid">
          <div class="quick-info-card">
            <div class="quick-info-text">
              <span>Portal Version</span>
              <strong>v1.1</strong>
            </div>
          </div>

          <div class="quick-info-card">
            <div class="quick-info-text">
              <span>Account Type</span>
              <strong>Student</strong>
            </div>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const settings = reactive({
  preferredLanguage: 'ENGLISH',
  timezone: 'Asia/Shanghai',
  theme: 'Light'
})

async function loadSettings() {
  const response = await api.get('/auth/me')
  const info = response.data?.data || {}
  settings.preferredLanguage = info.preferredLanguage || userStore.preferredLanguage || 'ENGLISH'
  userStore.setUserInfo(info)
}

async function saveSettings() {
  try {
    const response = await api.post('/auth/profile', {
      preferredLanguage: settings.preferredLanguage
    })
    userStore.setUserInfo(response.data?.data || { preferredLanguage: settings.preferredLanguage })
    ElMessage.success('Preferences saved.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to save preferences.')
  }
}

onMounted(loadSettings)
</script>

<style scoped src="../../website_template/student_web/settings.css"></style>
