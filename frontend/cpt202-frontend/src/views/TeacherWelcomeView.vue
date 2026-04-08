<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Teacher Dashboard</p>
        <h2>{{ dashboard.teacher?.name || 'Teacher workspace' }}</h2>
        <p class="muted">{{ dashboard.teacher?.department }} · {{ dashboard.teacher?.email }}</p>
      </div>
      <div class="quick-actions">
        <el-button plain @click="router.push('/teacher/applications')">Review applicants</el-button>
        <el-button plain @click="router.push('/teacher/projects')">Open projects</el-button>
        <el-button plain @click="router.push('/teacher/support')">Open support board</el-button>
      </div>
    </section>

    <section class="summary-grid">
      <article class="summary-card">
        <span>Total applications</span>
        <strong>{{ dashboard.summary?.totalApplications || 0 }}</strong>
      </article>
      <article class="summary-card">
        <span>Active offers</span>
        <strong>{{ dashboard.summary?.totalOffers || 0 }}</strong>
      </article>
      <article class="summary-card">
        <span>Accepted students</span>
        <strong>{{ dashboard.summary?.totalAccepted || 0 }}</strong>
      </article>
      <article class="summary-card accent">
        <span>Policy mode</span>
        <strong>{{ policyLabel }}</strong>
      </article>
    </section>

    <section class="grid">
      <article class="panel">
        <div class="panel-head">
          <h3>Current platform policies</h3>
          <p>These settings are controlled globally by administrators.</p>
        </div>
        <div class="policy-list">
          <div class="policy-item">
            <strong>Blind recruiting</strong>
            <p>{{ dashboard.policy?.blindRecruiting ? 'Enabled. Candidate identity fields are hidden in application review.' : 'Disabled. Full student information is visible.' }}</p>
          </div>
          <div class="policy-item">
            <strong>Second round</strong>
            <p>{{ dashboard.policy?.secondRoundEnabled ? 'Enabled for projects with vacancies.' : 'Not initialized yet.' }}</p>
          </div>
          <div class="policy-item">
            <strong>Recommendation strategy</strong>
            <p>{{ dashboard.policy?.recommendationPolicy || 'DEFAULT' }}</p>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <h3>Projects needing attention</h3>
          <p>Projects with remaining capacity or pending offer processing.</p>
        </div>
        <div class="task-list">
          <div v-for="project in focusProjects" :key="project.projectCode" class="task-item">
            <strong>{{ project.title }}</strong>
            <p>{{ project.projectCode }} · {{ project.currentMembers }}/{{ project.capacity }} members · {{ project.activeOfferCount }}/{{ project.offerLimit }} active offers</p>
          </div>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import api from '@/lib/api'

const router = useRouter()
const dashboard = ref({})

const focusProjects = computed(() =>
  (dashboard.value.projects || []).filter((project) => project.currentMembers < project.capacity || project.activeOfferCount < project.offerLimit).slice(0, 5)
)
const policyLabel = computed(() => {
  if (dashboard.value.policy?.blindRecruiting) return 'Blind mode'
  if (dashboard.value.policy?.secondRoundEnabled) return 'Second round'
  return 'Standard'
})

async function fetchDashboard() {
  const response = await api.get('/flow/teacher/dashboard')
  dashboard.value = response.data?.data || {}
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace, .grid { display: grid; gap: 18px; }
.hero-card, .summary-card, .panel {
  border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px;
}
.hero-card { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
.eyebrow { margin: 0 0 8px; color: #c98a4b; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.quick-actions { display: flex; flex-wrap: wrap; gap: 10px; }
.summary-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; }
.summary-card { display: grid; gap: 10px; background: #fffaf6; }
.summary-card strong { font-size: 34px; color: #243168; }
.summary-card span { color: #7d8198; }
.summary-card.accent { background: #fff0e8; }
.grid { grid-template-columns: 1.2fr 1fr; }
.panel-head { display: grid; gap: 6px; margin-bottom: 16px; }
.policy-list, .task-list { display: grid; gap: 12px; }
.policy-item, .task-item { border-radius: 18px; background: #f8f9ff; padding: 16px; line-height: 1.7; }
@media (max-width: 960px) {
  .hero-card { flex-direction: column; }
  .summary-grid, .grid { grid-template-columns: 1fr; }
}
</style>
