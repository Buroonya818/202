<template>
  <section class="workspace">
    <section class="panel">
      <div class="panel-head">
        <div>
          <p class="eyebrow">Teacher Settings</p>
          <h2>Preference Center</h2>
          <p class="muted">Save your preferred language for the teacher dashboard shell.</p>
        </div>
      </div>

      <div class="form-grid">
        <label class="field">
          <span>Preferred Language</span>
          <select v-model="preferredLanguage">
            <option value="ENGLISH">English</option>
            <option value="CHINESE">中文</option>
          </select>
        </label>
      </div>

      <div class="action-row">
        <el-button type="primary" @click="save">Save</el-button>
      </div>
    </section>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const preferredLanguage = ref('ENGLISH')

async function load() {
  const response = await api.get('/auth/me')
  const info = response.data?.data || {}
  preferredLanguage.value = info.preferredLanguage || 'ENGLISH'
  userStore.setUserInfo(info)
}

async function save() {
  try {
    const response = await api.post('/auth/profile', { preferredLanguage: preferredLanguage.value })
    userStore.setUserInfo(response.data?.data || { preferredLanguage: preferredLanguage.value })
    ElMessage.success('Teacher preferences saved.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to save settings.')
  }
}

onMounted(load)
</script>

<style scoped>
.page-wrap {
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --border: #e6ddd0;

  --text-main: #2f312f;
  --text-strong: #2a2a28;
  --text-muted: #736b61;
  --text-soft: #988d7f;

  --shadow-soft: 0 10px 30px rgba(60, 46, 32, 0.06);

  display: grid;
  gap: 18px;
  background: transparent;
}

.panel {
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
  padding: 22px;
  box-shadow: var(--shadow-soft);
}

.panel-head {
  margin-bottom: 18px;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--text-soft);
  font-weight: 700;
}

h2,
p {
  margin: 0;
}

h2 {
  color: var(--text-strong);
}

.muted {
  color: var(--text-muted);
  margin-top: 8px;
}

.form-grid {
  display: grid;
  gap: 14px;
  max-width: 360px;
}

.field {
  display: grid;
  gap: 8px;
  color: var(--text-main);
  font-weight: 700;
}

select {
  height: 46px;
  border: 1px solid var(--border);
  border-radius: 14px;
  padding: 0 14px;
  background: var(--surface);
  color: var(--text-main);
  outline: none;
}

.action-row {
  margin-top: 18px;
}
</style>