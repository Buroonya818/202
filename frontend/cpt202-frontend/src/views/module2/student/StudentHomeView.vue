<template>
  <section class="student-action-dashboard">
    <section class="page-title action-title">
      <div>
        <h2>Action Dashboard</h2>
        <p>Focus on your applications, notifications, and upcoming actions.</p>
      </div>

      <button class="primary-btn compact-primary" @click="router.push('/student/hall')">
        Browse Projects
      </button>
    </section>

    <section v-if="loadError" class="error-panel">
      <div>
        <h4>Dashboard data could not be loaded</h4>
        <p>{{ loadError }}</p>
      </div>
      <button class="text-btn" @click="loadDashboard">Retry</button>
    </section>

    <section class="status-strip">
      <button type="button" class="status-pill" @click="router.push('/student/tracker')">
        <span class="status-label">Application Slots</span>
        <strong>{{ usedApplicationCount }} / {{ applicationLimit }}</strong>
        <span class="status-detail">{{ remainingSlotText }}</span>
      </button>

      <button
        type="button"
        class="status-pill urgent"
        :class="{ active: pendingInterviewCount > 0 }"
        @click="router.push('/student/tracker')"
      >
        <span class="status-label">Interviews</span>
        <strong>{{ pendingInterviewCount }}</strong>
        <span class="status-detail">Waiting for your response or preparation</span>
      </button>

      <button
        type="button"
        class="status-pill urgent"
        :class="{ active: pendingOfferCount > 0 }"
        @click="router.push('/student/offer')"
      >
        <span class="status-label">Offers</span>
        <strong>{{ pendingOfferCount }}</strong>
        <span class="status-detail">Offers that need a decision</span>
      </button>

      <button
        type="button"
        class="status-pill profile-status"
        :class="{ incomplete: profileCompletion < 100 }"
        @click="router.push('/student/profile')"
      >
        <span class="status-label">Personal Info</span>
        <strong>{{ profileCompletion < 100 ? 'Incomplete' : 'Complete' }}</strong>
        <span class="status-detail">{{ profileCompletion }}% completed</span>
      </button>
    </section>

    <section class="panel applications-panel application-table-panel">
      <div class="panel-header">
        <div>
          <h3>My Applications</h3>
          <p class="panel-subtitle">
            Showing {{ dashboardApplications.length }} active or accepted records.
          </p>
        </div>

        <button class="text-link" @click="router.push('/student/tracker')">
          View all
        </button>
      </div>

      <div v-if="isLoading" class="loading-card">
        Loading your latest applications...
      </div>

      <div v-else-if="dashboardApplications.length" class="dashboard-table-wrapper">
        <div class="dashboard-table-head">
          <span>Project</span>
          <span>Supervisor</span>
          <span>Status</span>
          <span>Next Step</span>
          <span>Action</span>
        </div>

        <div
          v-for="application in dashboardApplications"
          :key="application.applicationId"
          class="dashboard-table-row"
        >
          <div class="project-info">
            <h4>{{ text(application.projectTitle) }}</h4>
            <p>{{ application.projectCode || `Application ID: ${application.applicationId}` }}</p>
          </div>

          <span class="table-text">
            {{ application.teacherName || application.teacher?.name || 'Supervisor not set' }}
          </span>

          <div class="status-cell">
            <span
              class="status"
              :class="phaseClass(applicationPhase(application))"
            >
              {{ phaseText(applicationPhase(application)) }}
            </span>
          </div>

          <span class="next-step-text">
            {{ applicationNextStep(application) }}
          </span>

          <div class="action-group">
            <button
              v-if="application.projectCode"
              class="text-btn"
              @click="openProject(application.projectCode)"
            >
              Project
            </button>

            <button
              class="text-btn"
              @click="router.push('/student/tracker')"
            >
              View
            </button>

            <button
              v-if="applicationPhase(application) === 'INTERVIEW_INVITED'"
              class="text-btn"
              @click="router.push('/student/tracker')"
            >
              Respond
            </button>

            <button
              v-if="applicationPhase(application) === 'OFFER_SENT'"
              class="text-btn"
              @click="router.push('/student/offer')"
            >
              Offer
            </button>

            <button
              v-if="applicationPhase(application) === 'ACCEPTED'"
              class="text-btn"
              @click="router.push('/student/workspace')"
            >
              Workspace
            </button>
          </div>
        </div>
      </div>

      <div v-else class="empty-action-card">
        <h4>No active applications</h4>
        <p>Submitted applications, interview invitations, offers, and accepted projects will appear here.</p>
        <button class="primary-btn" @click="router.push('/student/hall')">
          Browse Projects
        </button>
      </div>
    </section>

    <section class="dashboard-bottom-grid">
      <section class="panel notifications-panel">
        <div class="panel-header">
          <div>
            <h3>Recent Notifications</h3>
            <p class="panel-subtitle">Latest system and application updates.</p>
          </div>

          <button class="text-link" @click="openNotifications">
            Notification Center
          </button>
        </div>

        <div v-if="isLoading" class="loading-card compact-loading">
          Loading notifications...
        </div>

        <div v-else class="timeline-list">
          <div
            v-for="message in recentMessages"
            :key="message.id || `${message.title}-${message.createdAt}`"
            class="timeline-item"
          >
            <span class="timeline-dot"></span>

            <div>
              <h4>{{ message.title }}</h4>
              <p>{{ messageBody(message) }}</p>
              <small>{{ displayDateTime(message.createdAt) }}</small>
            </div>
          </div>

          <div v-if="!recentMessages.length" class="empty-lite">
            <h4>No recent notifications</h4>
            <p>Application updates and system notices will appear here.</p>
          </div>
        </div>
      </section>

      <section class="panel schedule-panel">
        <div class="panel-header">
          <div>
            <h3>My Schedule</h3>
            <p class="panel-subtitle">Upcoming interviews, offer deadlines, and actions.</p>
          </div>
        </div>

        <div v-if="isLoading" class="loading-card compact-loading">
          Loading schedule...
        </div>

        <div v-else class="schedule-list">
          <article
            v-for="item in scheduleItems"
            :key="item.id"
            class="schedule-item"
          >
            <div class="schedule-date">
              <strong>{{ item.dateLabel }}</strong>
              <span>{{ item.timeLabel }}</span>
            </div>

            <div class="schedule-copy">
              <span class="schedule-type" :class="item.typeClass">
                {{ item.type }}
              </span>
              <h4>{{ item.title }}</h4>
              <p>{{ item.description }}</p>
            </div>

            <button class="text-btn" @click="handleScheduleAction(item)">
              {{ item.actionText }}
            </button>
          </article>

          <div v-if="!scheduleItems.length" class="empty-lite">
            <h4>No upcoming schedule</h4>
            <p>New interviews and offer deadlines will appear here.</p>
          </div>
        </div>
      </section>
    </section>

    <FlowNotificationDrawer
      v-model="drawerVisible"
      :items="studentNotifications"
      title="Student Notification Center"
    />
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import FlowNotificationDrawer from '@/components/FlowNotificationDrawer.vue'
import { useStudentOverview } from '@/composables/useStudentOverview'
import { useFlowNotifications } from '@/composables/useFlowNotifications'

const router = useRouter()
const isLoading = ref(false)
const loadError = ref('')
const drawerVisible = ref(false)

const {
  overview: dashboard,
  fetchOverview: fetchDashboard,
  text,
  applicationPhase,
  phaseText,
  phaseClass,
  formatDateTime,
  fullProfileCompletionPercent
} = useStudentOverview()

const {
  studentNotifications,
  fetchStudentNotifications,
  markSeen
} = useFlowNotifications()

const summary = computed(() => dashboard.value.summary || {})
const applications = computed(() => dashboard.value.applications || [])
const recentMessages = computed(() => (dashboard.value.messages || []).slice(0, 5))
const profileCompletion = computed(() => fullProfileCompletionPercent())

const applicationLimit = computed(() => Number(summary.value.applicationSlotLimit || 5))
const usedApplicationCount = computed(() => {
  const summaryCount = summary.value.activeApplicationCount
  return Number.isFinite(Number(summaryCount)) ? Number(summaryCount) : applications.value.length
})
const remainingSlots = computed(() => Math.max(Number(summary.value.remainingSlots || 0), 0))
const remainingSlotText = computed(() => {
  if (summary.value.hasAcceptedOffer) return 'Locked after accepted offer'
  if (summary.value.secondRoundMode) return `${remainingSlots.value} slot left in collection round`
  return `${remainingSlots.value} slot left`
})

const pendingInterviewCount = computed(() => {
  return applications.value.filter((application) => {
    const phase = applicationPhase(application)
    return phase === 'INTERVIEW_INVITED' || (application.interviewSlots?.length && application.interviewAccepted == null)
  }).length
})

const pendingOfferCount = computed(() => {
  return applications.value.filter((application) => applicationPhase(application) === 'OFFER_SENT').length
})

const sortedApplications = computed(() => {
  return [...applications.value].sort((a, b) => urgencyScore(b) - urgencyScore(a))
})

const dashboardApplications = computed(() => {
  const visiblePhases = [
    'SUBMITTED',
    'INTERVIEW_INVITED',
    'INTERVIEW_CONFIRMED',
    'OFFER_SENT',
    'ACCEPTED'
  ]

  return sortedApplications.value
    .filter((application) => visiblePhases.includes(applicationPhase(application)))
    .slice(0, 5)
})

const scheduleItems = computed(() => {
  const items = []

  for (const application of applications.value) {
    const phase = applicationPhase(application)

    if (phase === 'INTERVIEW_INVITED' || (application.interviewSlots?.length && application.interviewAccepted == null)) {
      items.push({
        id: `interview-action-${application.applicationId}`,
        type: 'Action Required',
        typeClass: 'type-action',
        title: text(application.projectTitle),
        description: 'Choose an interview slot from the available options.',
        dateLabel: 'Pending',
        timeLabel: 'Respond now',
        actionText: 'Respond',
        route: '/student/tracker',
        priority: 100
      })
    }

    if (phase === 'INTERVIEW_CONFIRMED' && application.selectedInterviewSlot) {
      items.push({
        id: `interview-confirmed-${application.applicationId}`,
        type: 'Interview',
        typeClass: 'type-interview',
        title: text(application.projectTitle),
        description: 'Your interview has been confirmed.',
        dateLabel: extractDateLabel(application.selectedInterviewSlot),
        timeLabel: extractTimeLabel(application.selectedInterviewSlot),
        actionText: 'Prepare',
        route: '/student/tracker',
        priority: 80
      })
    }

    if (phase === 'OFFER_SENT' && application.offerExpireAt) {
      items.push({
        id: `offer-${application.applicationId}`,
        type: 'Offer Deadline',
        typeClass: 'type-offer',
        title: text(application.projectTitle),
        description: 'Respond to your offer before the deadline.',
        dateLabel: extractDateLabel(application.offerExpireAt),
        timeLabel: extractTimeLabel(application.offerExpireAt),
        actionText: 'View Offer',
        route: '/student/offer',
        priority: 120
      })
    }
  }

  return items
    .sort((a, b) => b.priority - a.priority)
    .slice(0, 5)
})

function urgencyScore(application) {
  const phase = applicationPhase(application)

  if (phase === 'OFFER_SENT') return 100
  if (phase === 'INTERVIEW_INVITED') return 90
  if (application.interviewSlots?.length && application.interviewAccepted == null) return 85
  if (phase === 'INTERVIEW_CONFIRMED') return 70
  if (phase === 'SUBMITTED') return 50
  if (phase === 'ACCEPTED') return 30
  if (phase === 'REJECTED' || phase === 'WITHDRAWN') return 10

  return 0
}

function applicationNextStep(application) {
  const phase = applicationPhase(application)

  if (phase === 'INTERVIEW_INVITED') {
    return 'Choose an interview slot'
  }

  if (phase === 'INTERVIEW_CONFIRMED') {
    return application.selectedInterviewSlot
      ? `Interview confirmed: ${displayDateTime(application.selectedInterviewSlot)}`
      : 'Interview confirmed'
  }

  if (phase === 'OFFER_SENT') {
    return application.offerExpireAt
      ? `Offer expires: ${displayDateTime(application.offerExpireAt)}`
      : 'Offer waiting for your response'
  }

  if (phase === 'ACCEPTED') {
    return 'Offer accepted. Check your workspace.'
  }

  if (phase === 'REJECTED') {
    return 'Application closed'
  }

  if (application.secondRoundApplication) {
    return 'Waiting for collection round review'
  }

  return 'Waiting for teacher review'
}

function displayDateTime(value) {
  if (!value) return '-'
  const formatted = formatDateTime(value)
  if (formatted !== '-') return formatted
  return typeof value === 'string' && value.trim() ? value.trim() : '-'
}

function extractDateLabel(value) {
  const displayed = displayDateTime(value)
  if (!displayed || displayed === '-') return '-'
  const parts = displayed.split(/\s+/).filter(Boolean)
  return (parts[0] || displayed).replace(',', '')
}

function extractTimeLabel(value) {
  const displayed = displayDateTime(value)
  if (!displayed || displayed === '-') return '-'
  const parts = displayed.split(/\s+/).filter(Boolean)
  return parts.length > 1 ? parts.slice(1).join(' ') : displayed
}

function messageBody(message) {
  return message.content || message.message || ''
}

function openProject(projectCode) {
  router.push({ name: 'student-project-detail', params: { projectCode } })
}

function handleScheduleAction(item) {
  router.push(item.route)
}

async function openNotifications() {
  try {
    await fetchStudentNotifications()
    drawerVisible.value = true
    markSeen('student')
  } catch (error) {
    console.error('Failed to fetch student notifications:', error)
  }
}

async function loadDashboard() {
  isLoading.value = true
  loadError.value = ''

  try {
    await fetchDashboard()
  } catch (error) {
    loadError.value = error.response?.data?.message || error.message || 'Please try again later.'
  } finally {
    isLoading.value = false
  }
}

onMounted(loadDashboard)
</script>

<style scoped src="../../../../website_template/student_web/index.css"></style>

<style scoped>
.student-action-dashboard {
  display: grid;
  gap: 20px;
}

.action-title {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.compact-primary {
  flex-shrink: 0;
  margin-top: 0;
}

.error-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  border: 1px solid #ffd0d0;
  border-radius: 18px;
  background: #fff7f7;
  padding: 16px 18px;
}

.error-panel h4 {
  margin: 0 0 4px;
  color: #8f2727;
  font-size: 15px;
}

.error-panel p {
  margin: 0;
  color: #9b5656;
  font-size: 13px;
}

.status-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.status-pill {
  border: 1px solid #ebeaf3;
  border-radius: 22px;
  background: #ffffff;
  padding: 22px 24px;
  min-height: 128px;
  display: grid;
  align-content: center;
  justify-items: start;
  gap: 9px;
  text-align: left;
  box-shadow: 0 12px 28px rgba(25, 60, 110, 0.06);
}

.status-pill:hover {
  border-color: #ffd6d6;
}

.status-label {
  color: #8790a7;
  font-size: 14px;
  font-weight: 700;
}

.status-pill strong {
  color: #24304f;
  font-size: 24px;
  line-height: 1.1;
  font-weight: 800;
}

.status-detail {
  color: #8a91a7;
  font-size: 12px;
  line-height: 1.35;
}

.status-pill.urgent.active {
  background: #fff7f7;
  border-color: #ffd6d6;
}

.profile-status.incomplete {
  background: #fffaf1;
  border-color: #f5d7a4;
}

.applications-panel {
  overflow: hidden;
}

.panel-subtitle {
  margin-top: 6px;
  color: #8a91a7;
  font-size: 14px;
}

.loading-card,
.empty-action-card,
.empty-lite {
  border: 1px dashed #d9cdbd;
  border-radius: 18px;
  background: #faf8f5;
}

.loading-card {
  padding: 18px;
  color: #7d8198;
  font-weight: 700;
}

.compact-loading {
  padding: 14px;
}

.empty-action-card {
  padding: 22px;
  display: grid;
  gap: 10px;
  justify-items: start;
}

.empty-action-card h4,
.empty-lite h4 {
  margin: 0;
  color: #263241;
}

.empty-action-card p,
.empty-lite p {
  margin: 0;
  color: #7d8198;
  line-height: 1.5;
}

.dashboard-bottom-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(320px, 0.9fr);
  gap: 18px;
}

.timeline-list,
.schedule-list {
  display: grid;
  gap: 12px;
}

.timeline-list,
.schedule-list {
  max-height: 400px;
  overflow-y: auto;
  padding-right: 6px;
}

.timeline-item {
  display: grid;
  grid-template-columns: 12px minmax(0, 1fr);
  gap: 12px;
  padding: 14px;
  border: 1px solid #ececf2;
  border-radius: 16px;
  background: #ffffff;
}

.timeline-dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: #ff6767;
  margin-top: 5px;
}

.timeline-item h4,
.schedule-item h4 {
  margin: 0 0 6px;
  color: #263241;
  font-size: 15px;
  line-height: 1.35;
}

.timeline-item p,
.schedule-copy p {
  margin: 0;
  color: #72798d;
  line-height: 1.5;
  font-size: 13px;
}

.timeline-item small {
  display: inline-block;
  margin-top: 6px;
  color: #a0a6b6;
  font-size: 12px;
}

.schedule-item {
  display: grid;
  grid-template-columns: 82px minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
  border: 1px solid #ececf2;
  border-radius: 16px;
  background: #ffffff;
  padding: 14px;
}

.schedule-date {
  display: grid;
  gap: 4px;
  color: #263241;
  min-width: 0;
}

.schedule-date strong,
.schedule-date span {
  overflow-wrap: anywhere;
}

.schedule-date strong {
  font-size: 14px;
}

.schedule-date span {
  font-size: 12px;
  color: #8a91a7;
}

.schedule-type {
  display: inline-flex;
  width: fit-content;
  margin-bottom: 6px;
  padding: 5px 9px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 800;
}

.type-action {
  background: #fff1f1;
  color: #ff6767;
}

.type-interview {
  background: #eef4ff;
  color: #4c6edb;
}

.type-offer {
  background: #fff7df;
  color: #b26a00;
}

.empty-lite {
  padding: 18px;
}

.text-link {
  border: none;
  background: none;
  color: #ff6767;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}

.dashboard-table-wrapper {
  overflow-x: auto;
  border: 1px solid #ececf2;
  border-radius: 18px;
  background: #ffffff;
}

.dashboard-table-head,
.dashboard-table-row {
  display: grid;
  grid-template-columns: minmax(240px, 1.6fr) minmax(130px, 0.9fr) minmax(130px, 0.8fr) minmax(220px, 1.3fr) minmax(170px, 0.9fr);
  gap: 16px;
  align-items: center;
  min-width: 960px;
}

.dashboard-table-head {
  padding: 14px 18px;
  background: #f7f8fc;
  color: #7d8198;
  font-size: 13px;
  font-weight: 800;
  border-bottom: 1px solid #ececf2;
}

.dashboard-table-row {
  padding: 16px 18px;
  border-bottom: 1px solid #f0f1f5;
}

.dashboard-table-row:last-child {
  border-bottom: none;
}

.project-info,
.schedule-copy {
  min-width: 0;
}

.project-info h4 {
  margin: 0 0 6px;
  color: #263241;
  font-size: 15px;
  line-height: 1.35;
  font-weight: 800;
}

.project-info p {
  margin: 0;
  color: #8a91a7;
  font-size: 13px;
  line-height: 1.4;
}

.table-text {
  color: #5d667c;
  font-size: 14px;
  line-height: 1.45;
}

.next-step-text {
  color: #4d5872;
  font-size: 14px;
  line-height: 1.5;
}

.action-group {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.text-btn {
  border: none;
  background: transparent;
  color: #ff6767;
  font-weight: 800;
  cursor: pointer;
  padding: 0;
}

.text-btn:hover,
.text-link:hover {
  text-decoration: underline;
}

.status-cell {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  min-width: 0;
}

.status.pending {
  background: #eef4ff;
  color: #4a78ff;
}

.status.provisional {
  background: #fff7df;
  color: #b26a00;
}

.status.accepted {
  background: #eaf7ee;
  color: #2d8a4a;
}

.status.rejected {
  background: #fff1f1;
  color: #cc3d3d;
}

.status.withdrawn {
  background: #f2f4fb;
  color: #68718c;
}

@media (max-width: 1180px) {
  .status-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dashboard-bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .action-title,
  .error-panel {
    flex-direction: column;
    align-items: stretch;
  }

  .status-strip {
    grid-template-columns: 1fr;
  }

  .schedule-item {
    grid-template-columns: 1fr;
    align-items: stretch;
  }
}
</style>
