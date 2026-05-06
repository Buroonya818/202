<template>
  <section class="page-wrap">
    <section class="hero-panel">
      <div class="hero-text">
        <p class="eyebrow">Teacher Dashboard</p>
        <h2>{{ dashboard.teacher?.name || 'Teacher Workspace' }}</h2>
        <p class="muted">
          {{ dashboard.teacher?.department || 'Department unavailable' }}
          <span v-if="dashboard.teacher?.email"> | {{ dashboard.teacher?.email }}</span>
        </p>
      </div>

      <div class="hero-actions">
        <el-button plain @click="router.push('/teacher/applications')">Review Applicants</el-button>
        <el-button plain @click="router.push('/teacher/projects')">Manage Projects</el-button>
      </div>
    </section>

    <section class="metric-grid">
      <article class="metric-card">
        <span>Active Projects</span>
        <strong>{{ (dashboard.projects || []).filter(p => !['COMPLETED', 'ARCHIVED'].includes(p.status)).length }}</strong>
      </article>

      <article class="metric-card">
        <span>Pending Applications</span>
        <strong>{{ pendingApplications }}</strong>
      </article>

      <article class="metric-card">
        <span>Offers Sent</span>
        <strong>{{ dashboard.summary?.totalOffers || 0 }}</strong>
      </article>

      <article class="metric-card">
        <span>Accepted Students</span>
        <strong>{{ dashboard.summary?.totalAccepted || 0 }}</strong>
      </article>
    </section>

    <section class="content-grid">
      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>Recent Activity</h3>
            <p>Track new applications, project vacancies, and follow-up items.</p>
          </div>
        </div>

        <div class="timeline-list">
          <div v-for="(item, index) in timelineItems" :key="index" class="timeline-item">
            <div class="timeline-dot" :class="item.kind"></div>
            <div class="timeline-card">
              <div class="timeline-top">
                <strong>{{ item.title }}</strong>
                <span>{{ item.time }}</span>
              </div>
              <p>{{ item.description }}</p>
              <div class="timeline-actions">
                <el-button size="small" plain @click="router.push(item.actionPath)">
                  {{ item.actionLabel }}
                </el-button>
              </div>
            </div>
          </div>

          <div v-if="!timelineItems.length" class="empty-lite">
            No recent activity yet.
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>Today's Schedule</h3>
            <p>Confirmed interviews and meeting details for today.</p>
          </div>
        </div>

        <div class="agenda-list">
          <div v-for="(agenda, index) in agendaItems" :key="index" class="agenda-card">
            <div class="agenda-top">
              <strong>{{ agenda.time }}</strong>
              <span>{{ agenda.mode }}</span>
            </div>

            <div class="agenda-body">
              <strong>{{ agenda.student }}</strong>
              <p>{{ agenda.project }}</p>

              <el-button
                v-if="agenda.link"
                size="small"
                plain
                @click="openAgendaLink(agenda.link)"
              >
                Open Meeting
              </el-button>

              <p v-else class="location-copy">{{ agenda.location }}</p>
            </div>
          </div>

          <div v-if="!agendaItems.length" class="empty-lite">
            No confirmed interviews today.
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
import { deriveApplicationPhase } from '@/composables/studentFlowShared'

const router = useRouter()
const dashboard = ref({})

const pendingApplications = computed(() =>
  (dashboard.value.applications || []).filter((item) => deriveApplicationPhase(item) === 'SUBMITTED').length
)

const timelineItems = computed(() => {
  const items = []
  const applications = dashboard.value.applications || []
  const projects = dashboard.value.projects || []

  const pendingList = applications.filter((item) => deriveApplicationPhase(item) === 'SUBMITTED')
  if (pendingList.length) {
    const first = pendingList[0]
    items.push({
      kind: 'apply',
      title: `${first.student?.name || 'A student'} and ${Math.max(pendingList.length - 1, 0)} more submitted applications`,
      description: first.projectTitle || first.projectCode || 'Application record',
      time: formatDate(first.applyTime),
      actionPath: '/teacher/applications',
      actionLabel: 'Review'
    })
  }

  const vacancyProject = projects.find(
    (project) => Number(project.currentMembers || 0) < Number(project.capacity || 0)
  )
  if (vacancyProject) {
    items.push({
      kind: 'project',
      title: `${vacancyProject.title} still has openings`,
      description: `Current members ${vacancyProject.currentMembers || 0}/${vacancyProject.capacity || 0}. Review candidates or open the supplementary round when eligible.`,
      time: 'Project status',
      actionPath: '/teacher/projects',
      actionLabel: 'View Project'
    })
  }

  if (applications.some((item) => deriveApplicationPhase(item) === 'OFFER_SENT')) {
    items.push({
      kind: 'follow',
      title: 'Offers are waiting for student responses',
      description: 'Check the Applications page to follow up on offer decisions and candidate status.',
      time: 'Reminder',
      actionPath: '/teacher/applications',
      actionLabel: 'Continue'
    })
  }

  return items.slice(0, 5)
})

const agendaItems = computed(() => {
  const acceptedInterviews = (dashboard.value.applications || [])
    .filter((item) => deriveApplicationPhase(item) === 'INTERVIEW_CONFIRMED' && item.selectedInterviewSlot)
    .slice(0, 5)

  return acceptedInterviews.map((item) => ({
    time: String(item.selectedInterviewSlot),
    mode: item.interviewMode === 'offline' ? 'Offline' : 'Online',
    student: item.student?.name || 'Student',
    project: item.projectTitle || item.projectCode || 'Untitled project',
    link: item.interviewMode === 'offline' ? '' : (item.interviewLocationOrLink || ''),
    location: item.interviewMode === 'offline' ? (item.interviewLocationOrLink || 'Location TBD') : ''
  }))
})

function formatDate(value) {
  if (!value) return 'Just now'
  try {
    return new Date(String(value).replace(' ', 'T')).toLocaleString()
  } catch {
    return String(value)
  }
}

function openAgendaLink(link) {
  window.open(link, '_blank')
}

async function fetchDashboard() {
  try {
    const response = await api.get('/flow/teacher/dashboard')
    dashboard.value = response.data?.data || {}
  } catch {
    dashboard.value = {}
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.page-wrap {
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --surface-muted: #f1ebe1;
  --border: #e6ddd0;
  --border-strong: #d9cdbd;

  --text-main: #2f312f;
  --text-strong: #2a2a28;
  --text-muted: #736b61;
  --text-soft: #988d7f;

  --primary: #7a6856;
  --primary-soft: #efe5d8;

  --shadow-soft: 0 10px 30px rgba(60, 46, 32, 0.06);

  display: grid;
  gap: 18px;
  background: transparent;
}

.hero-panel,
.metric-card,
.panel {
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
  padding: 22px;
  box-shadow: var(--shadow-soft);
}

.hero-panel {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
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
h3,
p {
  margin: 0;
}

.hero-text h2,
.panel-head h3 {
  color: var(--text-strong);
}

.muted {
  color: var(--text-muted);
  margin-top: 8px;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.metric-card {
  display: grid;
  gap: 10px;
}

.metric-card span {
  color: var(--text-muted);
  font-weight: 700;
}

.metric-card strong {
  font-size: 30px;
  color: var(--text-strong);
}

.content-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 18px;
}

.panel {
  display: grid;
  gap: 18px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: flex-start;
  border-bottom: 1px solid var(--border);
  padding-bottom: 12px;
}

.panel-head p {
  color: var(--text-muted);
  margin-top: 6px;
}

.timeline-list,
.agenda-list {
  display: grid;
  gap: 14px;
}

.timeline-item {
  display: grid;
  grid-template-columns: 14px 1fr;
  gap: 14px;
}

.timeline-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  margin-top: 9px;
}

.timeline-dot.apply {
  background: var(--primary);
}

.timeline-dot.project {
  background: #8f7b66;
}

.timeline-dot.follow {
  background: #ad9983;
}

.timeline-card,
.agenda-card {
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface);
  padding: 16px;
}

.timeline-top,
.agenda-top {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: flex-start;
  margin-bottom: 10px;
}

.timeline-top strong,
.agenda-top strong,
.agenda-body strong {
  color: var(--text-strong);
}

.timeline-top span,
.agenda-top span {
  color: var(--text-soft);
  font-size: 13px;
  white-space: nowrap;
}

.timeline-card p,
.agenda-body p {
  color: var(--text-muted);
  line-height: 1.7;
}

.timeline-actions {
  margin-top: 12px;
}

.agenda-body {
  display: grid;
  gap: 8px;
}

.location-copy {
  font-size: 14px;
}

.empty-lite {
  border: 1px dashed var(--border-strong);
  border-radius: 18px;
  padding: 24px 16px;
  text-align: center;
  background: var(--surface-soft);
  color: var(--text-soft);
}

@media (max-width: 1100px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .content-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .hero-panel,
  .panel-head,
  .timeline-top,
  .agenda-top {
    flex-direction: column;
    align-items: flex-start;
  }

  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>
