<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 2</p>
        <h2>Supplementary Round</h2>
        <p class="muted">Initialize the global window first; teachers then open eligible underfilled projects.</p>
      </div>
      <el-button type="primary" :disabled="dashboard.policy?.secondRoundEnabled" @click="enableSecondRound">
        {{ dashboard.policy?.secondRoundEnabled ? 'Supplementary Round Enabled' : 'Initialize Round' }}
      </el-button>
    </section>

    <section class="impact-card">
      <strong>Opening impact</strong>
      <p>Opening the supplementary round closes ordinary unfinished applications. Normal PENDING and PROVISIONAL_ACCEPTED applications become WITHDRAWN.</p>
      <p>Pending exit requests expire. Accepted students remain accepted and stay in their original project teams.</p>
      <p>After the global window opens, teachers must open each underfilled project before students can apply to it.</p>
      <p class="muted">Special requests keep their original workflow and are not merged into the supplementary round.</p>
    </section>

    <section class="summary-row">
      <article class="summary-card"><span>Unmatched Students</span><strong>{{ dashboard.summary?.unmatchedStudents || 0 }}</strong></article>
      <article class="summary-card"><span>Vacancy Projects</span><strong>{{ dashboard.summary?.vacancyProjects || 0 }}</strong></article>
      <article class="summary-card warning"><span>Pending Exit Requests</span><strong>{{ dashboard.summary?.pendingExitRequests || 0 }}</strong></article>
    </section>

    <section class="list-card">
      <h3>Vacancy Projects</h3>
      <div v-for="project in dashboard.vacancyProjects || []" :key="project.projectCode" class="list-item">
        <strong>{{ project.title }}</strong>
        <p>{{ project.teacherName }} | {{ project.currentMembers }}/{{ project.capacity }} filled | {{ project.vacancies }} vacancies</p>
        <p class="request-state">
          {{ projectCollectionState(project) }}
        </p>
      </div>
      <div v-if="!(dashboard.vacancyProjects || []).length" class="empty-state">No vacancy projects available.</div>
    </section>

    <section class="list-card">
      <h3>Pending Exit Requests</h3>
      <div v-for="request in dashboard.pendingExitRequests || []" :key="request.memberId" class="list-item warning-item">
        <strong>{{ request.studentName }} / {{ request.projectTitle }}</strong>
        <p>{{ request.teacherName }} / {{ request.projectCode }}</p>
        <p class="request-state">{{ request.reason || 'No reason provided.' }}</p>
      </div>
      <div v-if="!(dashboard.pendingExitRequests || []).length" class="empty-state">No pending accepted-student exit requests.</div>
    </section>
  </section>
</template>

<script setup>
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAdminDashboard } from './useAdminDashboard'

const { dashboard, fetchDashboard, initializeSecondRound } = useAdminDashboard()

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

function projectCollectionState(project) {
  if (project.secondRoundRequested) {
    return `Supplementary Round opened${project.secondRoundRequestedAt ? ` at ${formatDate(project.secondRoundRequestedAt)}` : ''}`
  }
  if (dashboard.value?.policy?.secondRoundEnabled) {
    return 'Waiting for the teacher to open this project.'
  }
  return 'Global supplementary round is not open yet.'
}

async function enableSecondRound() {
  try {
    await ElMessageBox.confirm(
      'Opening the supplementary round will close ordinary unfinished applications and expire pending exit requests. Teachers still need to open each underfilled project before students can apply. Continue?',
      'Initialize Supplementary Round',
      { confirmButtonText: 'Continue', cancelButtonText: 'Cancel', type: 'warning' }
    )
    await ElMessageBox.confirm(
      'Final confirmation: initialize the supplementary round now?',
      'Confirm Initialization',
      { confirmButtonText: 'Initialize', cancelButtonText: 'Cancel', type: 'warning' }
    )
    const response = await initializeSecondRound()
    ElMessage.success(response.data?.message || 'Supplementary Round enabled.')
    await fetchDashboard()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error.response?.data?.message || 'Supplementary Round initialization failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .summary-card, .impact-card, .list-card { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.hero-card { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
.impact-card { display: grid; gap: 8px; border-color: #ffd8c7; background: #fffaf6; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted, .request-state { color: #7d8198; }
.summary-row { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; }
.summary-card { display: grid; gap: 10px; background: #fffaf6; }
.summary-card.warning { background: #fff6f2; border-color: #ffd8c7; }
.summary-card strong { font-size: 34px; color: #243168; }
.list-card { display: grid; gap: 14px; }
.list-item { border-radius: 18px; background: #f8f9ff; padding: 16px; line-height: 1.7; }
.warning-item { background: #fff6f2; }
.empty-state { border: 1px dashed #d8dbe8; border-radius: 14px; padding: 18px; color: #7d8198; background: #fff; text-align: center; }
@media (max-width: 720px) {
  .hero-card { flex-direction: column; }
  .summary-row { grid-template-columns: 1fr; }
}
</style>
