<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 3</p>
        <h2>Global blind recruiting</h2>
        <p class="muted">When enabled, teacher-facing applicant identity details are hidden and resumes remain visible.</p>
      </div>
      <el-switch
        :model-value="!!dashboard.policy?.blindRecruiting"
        active-text="Enabled"
        inactive-text="Disabled"
        @change="toggleMode"
      />
    </section>

    <section class="info-card">
      <h3>Current effect</h3>
      <p v-if="dashboard.policy?.blindRecruiting">
        Teachers see applicants as anonymous candidates. Department, major, grade, and personal profile summary are hidden in the review center.
      </p>
      <p v-else>
        Teachers can see full applicant identity fields in the review center.
      </p>
    </section>
  </section>
</template>

<script setup>
import { onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const { dashboard, fetchDashboard, toggleBlindRecruiting } = useAdminDashboard()

async function toggleMode(value) {
  try {
    const response = await toggleBlindRecruiting(value)
    ElMessage.success(response.data?.message || 'Blind recruiting updated.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Blind recruiting update failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .info-card { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.hero-card { display: flex; justify-content: space-between; gap: 16px; align-items: center; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted, .info-card p { color: #7d8198; line-height: 1.8; }
@media (max-width: 720px) {
  .hero-card { flex-direction: column; align-items: flex-start; }
}
</style>
