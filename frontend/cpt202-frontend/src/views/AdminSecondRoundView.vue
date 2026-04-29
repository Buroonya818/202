<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 2</p>
        <h2>征集志愿 initialization</h2>
        <p class="muted">Initialize the global window first; teachers then open eligible underfilled projects.</p>
      </div>
      <el-button type="primary" :disabled="dashboard.policy?.secondRoundEnabled" @click="enableSecondRound">
        {{ dashboard.policy?.secondRoundEnabled ? '征集志愿 already enabled' : 'Initialize global 征集志愿' }}
      </el-button>
    </section>

    <section class="impact-card">
      <strong>Opening impact</strong>
      <p>开放征集志愿会关闭普通未完成申请：普通 PENDING / PROVISIONAL_ACCEPTED 将统一变为 WITHDRAWN。</p>
      <p>未审批的退出申请将不再生效；学生仍保持 ACCEPTED，并继续属于原项目成员。</p>
      <p>开放后，老师只能为未招满项目开启征集志愿；项目开启后才会出现在学生大厅。</p>
      <p class="muted">Special request 保持原流程，不会并入征集志愿。</p>
    </section>

    <section class="summary-row">
      <article class="summary-card"><span>Unmatched students</span><strong>{{ dashboard.summary?.unmatchedStudents || 0 }}</strong></article>
      <article class="summary-card"><span>Vacancy projects</span><strong>{{ dashboard.summary?.vacancyProjects || 0 }}</strong></article>
      <article class="summary-card warning"><span>Pending exit requests</span><strong>{{ dashboard.summary?.pendingExitRequests || 0 }}</strong></article>
    </section>

    <section class="list-card">
      <h3>Vacancy projects</h3>
      <div v-for="project in dashboard.vacancyProjects || []" :key="project.projectCode" class="list-item">
        <strong>{{ project.title }}</strong>
        <p>{{ project.teacherName }} · {{ project.currentMembers }}/{{ project.capacity }} filled · {{ project.vacancies }} vacancies</p>
        <p class="request-state">
          {{ projectCollectionState(project) }}
        </p>
      </div>
      <div v-if="!(dashboard.vacancyProjects || []).length" class="empty-state">No vacancy project available.</div>
    </section>

    <section class="list-card">
      <h3>Pending exit requests</h3>
      <div v-for="request in dashboard.pendingExitRequests || []" :key="request.memberId" class="list-item warning-item">
        <strong>{{ request.studentName }} / {{ request.projectTitle }}</strong>
        <p>{{ request.teacherName }} / {{ request.projectCode }}</p>
        <p class="request-state">{{ request.reason || 'No reason provided.' }}</p>
      </div>
      <div v-if="!(dashboard.pendingExitRequests || []).length" class="empty-state">No pending accepted-student exit request.</div>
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

function projectCollectionState(project) {
  if (project.secondRoundRequested) {
    return `征集志愿已开启${project.secondRoundRequestedAt ? ` at ${formatDate(project.secondRoundRequestedAt)}` : ''}`
  }
  if (dashboard.value?.policy?.secondRoundEnabled) {
    return '等待老师开启征集志愿'
  }
  return '全局征集志愿未开放，项目级开启锁定'
}

async function enableSecondRound() {
  try {
    await ElMessageBox.confirm(
      'Opening global 征集志愿 will close ordinary unfinished applications and expire pending exit requests. Teachers still need to open each underfilled project before students can apply. Continue?',
      'First confirmation: initialize 征集志愿',
      { confirmButtonText: 'Continue', cancelButtonText: 'Cancel', type: 'warning' }
    )
    await ElMessageBox.confirm(
      'Final confirmation: proceed with 征集志愿 initialization now?',
      'Second confirmation: irreversible broadcast',
      { confirmButtonText: 'Initialize', cancelButtonText: 'Cancel', type: 'error' }
    )
    const response = await initializeSecondRound()
    ElMessage.success(response.data?.message || '征集志愿 enabled.')
    await fetchDashboard()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error.response?.data?.message || '征集志愿 initialization failed.')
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
