<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 2</p>
        <h2>Second-round initialization</h2>
        <p class="muted">Vacancy projects remain open to unmatched students after initialization.</p>
      </div>
      <el-button type="primary" :disabled="dashboard.policy?.secondRoundEnabled" @click="enableSecondRound">
        {{ dashboard.policy?.secondRoundEnabled ? 'Second round already enabled' : 'Initialize second round' }}
      </el-button>
    </section>

    <section class="summary-row">
      <article class="summary-card"><span>Unmatched students</span><strong>{{ dashboard.summary?.unmatchedStudents || 0 }}</strong></article>
      <article class="summary-card"><span>Vacancy projects</span><strong>{{ dashboard.summary?.vacancyProjects || 0 }}</strong></article>
    </section>

    <section class="list-card">
      <div v-for="project in dashboard.vacancyProjects || []" :key="project.projectCode" class="list-item">
        <strong>{{ project.title }}</strong>
        <p>{{ project.teacherName }} · {{ project.currentMembers }}/{{ project.capacity }} filled · {{ project.vacancies }} vacancies</p>
        <p class="request-state">
          {{ project.secondRoundRequested ? `Request submitted${project.secondRoundRequestedAt ? ` at ${formatDate(project.secondRoundRequestedAt)}` : ''}` : 'No teacher request yet' }}
        </p>
      </div>
    </section>
  </section>
</template>

<script setup>
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const { dashboard, fetchDashboard, initializeSecondRound } = useAdminDashboard()

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

async function enableSecondRound() {
  try {
    await ElMessageBox.confirm(
      'This will initialize the second round for all vacancy projects that requested it and dispatch notifications to unmatched students and underfilled project supervisors. Continue?',
      'First confirmation: initialize second round',
      { confirmButtonText: 'Continue', cancelButtonText: 'Cancel', type: 'warning' }
    )
    await ElMessageBox.confirm(
      'Final confirmation: proceed with second-round initialization now?',
      'Second confirmation: irreversible broadcast',
      { confirmButtonText: 'Initialize', cancelButtonText: 'Cancel', type: 'error' }
    )
    const response = await initializeSecondRound()
    ElMessage.success(response.data?.message || 'Second round enabled.')
    await fetchDashboard()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error.response?.data?.message || 'Second round initialization failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .summary-card, .list-card { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.hero-card { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, p { margin: 0; }
.muted, .request-state { color: #7d8198; }
.summary-row { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; }
.summary-card { display: grid; gap: 10px; background: #fffaf6; }
.summary-card strong { font-size: 34px; color: #243168; }
.list-card { display: grid; gap: 14px; }
.list-item { border-radius: 18px; background: #f8f9ff; padding: 16px; line-height: 1.7; }
@media (max-width: 720px) {
  .hero-card { flex-direction: column; }
  .summary-row { grid-template-columns: 1fr; }
}
</style>
