<template>
  <section class="page-wrap">
    <section class="panel">
      <div class="panel-head">
        <div>
          <p class="eyebrow">Teacher Settings</p>
          <h2>Settings</h2>
          <p class="muted">Keep language preferences separate from profile editing.</p>
        </div>
      </div>

      <div class="settings-grid">
        <label class="field">
          <span>Preferred Language</span>
          <select v-model="settings.preferredLanguage">
            <option value="ENGLISH">English</option>
            <option value="CHINESE">中文</option>
          </select>
        </label>
      </div>

      <div class="action-row">
        <el-button type="primary" @click="saveSettings">Save Preferences</el-button>
      </div>
    </section>

    <section class="panel info-panel">
      <div class="panel-head">
        <div>
          <p class="eyebrow">Quick Info</p>
          <h2>Account Snapshot</h2>
        </div>
      </div>

      <div class="info-grid">
        <div class="info-card">
          <span>Account Type</span>
          <strong>Teacher</strong>
        </div>
        <div class="info-card">
          <span>Current Language</span>
          <strong>{{ settings.preferredLanguage === 'CHINESE' ? '中文' : 'English' }}</strong>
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
  preferredLanguage: 'ENGLISH'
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
p {
  margin: 0;
}

.muted {
  color: #7d8198;
}

.settings-grid {
  display: grid;
  gap: 14px;
}

.field {
  display: grid;
  gap: 8px;
  color: #52576d;
}

select {
  border: 1px solid #e6e7f0;
  border-radius: 14px;
  padding: 12px 14px;
  font: inherit;
}

.action-row {
  margin-top: 18px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.info-card {
  border: 1px solid #ececf2;
  border-radius: 18px;
  background: #faf8f5;
  padding: 18px;
  display: grid;
  gap: 8px;
}

.info-card span {
  color: #7d8198;
  font-size: 13px;
}

.info-card strong {
  color: #243168;
  font-size: 22px;
}

@media (max-width: 720px) {
  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>
