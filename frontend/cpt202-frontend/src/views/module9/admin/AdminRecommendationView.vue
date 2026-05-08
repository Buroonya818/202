<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 5</p>
        <h2>Recommendation policy tuning</h2>
        <p class="muted">Change the project ordering logic shown to students on the dashboard and project hall.</p>
      </div>
      <el-button type="primary" @click="savePolicy">Save policy</el-button>
    </section>

    <section class="option-grid">
      <label v-for="option in options" :key="option.value" class="option-card" :class="{ active: selectedPolicy === option.value }">
        <input v-model="selectedPolicy" type="radio" :value="option.value">
        <div>
          <strong>{{ option.label }}</strong>
          <p>{{ option.description }}</p>
        </div>
      </label>
    </section>
  </section>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useAdminDashboard } from './useAdminDashboard'

const { dashboard, fetchDashboard, updateRecommendationPolicy } = useAdminDashboard()
const selectedPolicy = ref('DEFAULT')

const options = [
  { value: 'DEFAULT', label: 'Default', description: 'Sort by most recently created available projects.' },
  { value: 'INTERDISCIPLINARY_HORIZON_BROADENING', label: 'Interdisciplinary Horizon Broadening', description: 'Prioritize projects supervised by teachers from departments other than the student\'s own, encouraging cross-disciplinary exploration.' },
  { value: 'TECHNICAL_DEEP_DIVE', label: 'Technical Deep-Dive', description: 'Prioritize projects with the strongest student skill overlap.' }
]

watch(
  () => dashboard.value.policy?.recommendationPolicy,
  (value) => {
    if (value) selectedPolicy.value = value
  },
  { immediate: true }
)

async function savePolicy() {
  try {
    const response = await updateRecommendationPolicy(selectedPolicy.value)
    ElMessage.success(response.data?.message || 'Recommendation policy saved.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Recommendation policy update failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace, .option-grid { display: grid; gap: 18px; }
.hero-card, .option-card { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.hero-card { display: flex; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, p { margin: 0; }
.muted { color: #7d8198; }
.option-card { display: flex; gap: 14px; align-items: flex-start; cursor: pointer; background: #fffaf6; }
.option-card.active { border-color: #d16944; box-shadow: 0 10px 24px rgba(209, 105, 68, 0.12); }
.option-card input { margin-top: 4px; }
.option-card strong { display: block; margin-bottom: 6px; color: #243168; }
.option-card p { color: #7d8198; line-height: 1.7; }
@media (max-width: 720px) {
  .hero-card { flex-direction: column; }
}
</style>
