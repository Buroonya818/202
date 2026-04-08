<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Administration</p>
        <h2>System overview</h2>
        <p class="muted">Manage all five PBIs from one place and monitor the live state of the platform.</p>
      </div>
      <el-button plain @click="fetchDashboard">Refresh</el-button>
    </section>

    <section class="summary-grid">
      <article class="summary-card"><span>Active accounts</span><strong>{{ dashboard.summary?.activeAccounts || 0 }}</strong></article>
      <article class="summary-card"><span>Student accounts</span><strong>{{ dashboard.summary?.studentAccounts || 0 }}</strong></article>
      <article class="summary-card"><span>Teacher accounts</span><strong>{{ dashboard.summary?.teacherAccounts || 0 }}</strong></article>
      <article class="summary-card accent"><span>Flagged posts</span><strong>{{ dashboard.summary?.flaggedPosts || 0 }}</strong></article>
    </section>

    <section class="grid">
      <article class="panel">
        <div class="panel-head">
          <h3>Policy status</h3>
        </div>
        <div class="policy-list">
          <div class="policy-item">
            <strong>Blind recruiting</strong>
            <p>{{ dashboard.policy?.blindRecruiting ? 'Enabled' : 'Disabled' }}</p>
          </div>
          <div class="policy-item">
            <strong>Second round</strong>
            <p>{{ dashboard.policy?.secondRoundEnabled ? `Enabled since ${formatDate(dashboard.policy?.secondRoundInitializedAt)}` : 'Not initialized' }}</p>
          </div>
          <div class="policy-item">
            <strong>Recommendation policy</strong>
            <p>{{ dashboard.policy?.recommendationPolicy || 'DEFAULT' }}</p>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <h3>Vacancy snapshot</h3>
        </div>
        <div class="list">
          <div v-for="project in (dashboard.vacancyProjects || []).slice(0, 5)" :key="project.projectCode" class="list-item">
            <strong>{{ project.title }}</strong>
            <p>{{ project.teacherName }} · {{ project.vacancies }} vacancies</p>
          </div>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { onMounted } from 'vue'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const { dashboard, fetchDashboard } = useAdminDashboard()

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace, .grid { display: grid; gap: 18px; }
.hero-card, .summary-card, .panel {
  border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px;
}
.hero-card { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.summary-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; }
.summary-card { display: grid; gap: 10px; background: #fffaf6; }
.summary-card strong { font-size: 34px; color: #243168; }
.summary-card span { color: #7d8198; }
.summary-card.accent { background: #fff0e8; }
.grid { grid-template-columns: 1fr 1fr; }
.policy-list, .list { display: grid; gap: 12px; }
.policy-item, .list-item { border-radius: 18px; background: #f8f9ff; padding: 16px; line-height: 1.7; }
@media (max-width: 960px) {
  .hero-card { flex-direction: column; }
  .summary-grid, .grid { grid-template-columns: 1fr; }
}
</style>
