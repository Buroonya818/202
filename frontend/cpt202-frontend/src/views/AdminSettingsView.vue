<template>
  <section class="workspace">
    <section class="panel">
      <div class="panel-head">
        <div>
          <p class="eyebrow">Admin Settings</p>
          <h2>Preference Center</h2>
          <p class="muted">Save your preferred language for the administration console shell.</p>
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
    ElMessage.success('Admin preferences saved.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to save settings.')
  }
}

onMounted(load)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.panel { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.panel-head { margin-bottom: 18px; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, p { margin: 0; }
.muted { color: #7d8198; }
.form-grid { display: grid; gap: 14px; max-width: 360px; }
.field { display: grid; gap: 8px; color: #52576d; }
select { height: 44px; border: 1px solid #e6e7f0; border-radius: 14px; padding: 0 14px; }
.action-row { margin-top: 18px; }
</style>
