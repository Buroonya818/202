<template>
  <section>
    <el-alert
      v-if="hasAcceptedOffer()"
      title="You have accepted an offer"
      type="success"
      description="Your admission is confirmed. New applications are locked, and unfinished applications are closed automatically."
      show-icon
      :closable="false"
      class="accepted-offer-banner"
    />

    <section class="overview-grid">
      <div class="stat-card soft-peach">
        <h3>Interview Invites</h3>
        <div class="stat-number">{{ interviewInvitations.length }}</div>
        <p>{{ interviewInvitations.length }} invite(s) waiting for your response</p>
      </div>
      <div class="stat-card soft-blue">
        <h3>Scheduled Interviews</h3>
        <div class="stat-number">{{ scheduledInterviews.length }}</div>
        <p>Confirmed interview arrangements</p>
      </div>
      <div class="stat-card soft-purple">
        <h3>Offers</h3>
        <div class="stat-number">{{ offers.length }}</div>
        <p>{{ offers.length }} offer(s) waiting for a decision</p>
      </div>
      <div class="activity-card">
        <h3>Status Summary</h3>
        <div class="activity-body">
          <p><strong>Interview invites:</strong> {{ interviewInvitations.length }}</p>
          <p><strong>Scheduled interviews:</strong> {{ scheduledInterviews.length }}</p>
          <p><strong>Pending offers:</strong> {{ offers.length }}</p>
          <p><strong>Closed records:</strong> {{ terminalResults.length }}</p>
        </div>
        <button class="primary-btn" @click="fetchDashboard">Refresh</button>
      </div>
    </section>

    <section class="middle-grid">
      <div class="panel">
        <div class="panel-header">
          <div>
            <h3>Interview Invitations</h3>
            <p>Respond to invitations and prepare for upcoming interviews.</p>
          </div>
        </div>

        <div class="interview-list">
          <div
            v-for="application in interviewCards"
            :key="application.applicationId"
            class="interview-card"
            :class="{ 'highlight-card': canRespondInterview(application) }"
          >
            <div class="card-top-row">
              <div>
                <span v-if="canRespondInterview(application)" class="badge">Action Required</span>
                <h4>{{ text(application.projectTitle) }}</h4>
                <p>{{ text(application.teacherName) }}</p>
              </div>
              <span class="status" :class="canRespondInterview(application) ? 'interview' : 'scheduled'">
                {{ phaseText(applicationPhase(application)) }}
              </span>
            </div>

            <div class="detail-grid">
              <div class="detail-item">
                <span class="detail-label">Date</span>
                <strong>{{ interviewDate(application) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Time</span>
                <strong>{{ interviewTime(application) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Mode</span>
                <strong>{{ interviewModeText(application) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">{{ interviewAccessLabel(application) }}</span>
                <strong v-if="!interviewAccessIsLink(application)">{{ interviewAccessText(application) }}</strong>
                <a
                  v-else
                  class="detail-link"
                  :href="application.interviewLocationOrLink"
                  target="_blank"
                  rel="noreferrer"
                >
                  {{ application.interviewLocationOrLink }}
                </a>
              </div>
            </div>

            <div v-if="canRespondInterview(application)" class="slot-picker">
              <label class="detail-label">Available Slots</label>
              <el-radio-group v-model="selectedSlots[application.applicationId]">
                <el-radio v-for="slot in application.interviewSlots || []" :key="slot" :value="slot">
                  <span class="slot-option-text">
                    <span>{{ formatInterviewSlotParts(slot).date }}</span>
                    <strong>{{ formatInterviewSlotParts(slot).time }}</strong>
                  </span>
                </el-radio>
              </el-radio-group>
            </div>

            <div class="card-actions">
              <button v-if="canRespondInterview(application)" class="ghost-btn" @click="respondInterview(application.applicationId, false, null)">Decline</button>
              <button v-if="canRespondInterview(application)" class="secondary-btn" @click="acceptSelectedSlot(application)">Accept Slot</button>
              <button v-if="!canRespondInterview(application)" class="secondary-btn" @click="fetchDashboard">View Details</button>
            </div>
          </div>
        </div>
      </div>

      <div class="panel side-panel">
        <div class="panel-header">
          <div>
            <h3>Upcoming Schedule</h3>
            <p>Your next actions</p>
          </div>
        </div>
        <div class="schedule-list">
          <div v-for="item in scheduleItems" :key="item.title" class="schedule-item" :class="{ 'urgent-item': item.urgent }">
            <h4>{{ item.title }}</h4>
            <p>{{ item.project }}</p>
            <span>{{ item.time }}</span>
          </div>
        </div>
      </div>
    </section>

    <section class="bottom-grid">
      <div class="panel">
        <div class="panel-header">
          <div>
            <h3>Offers</h3>
            <p>Track final decisions and respond before deadlines.</p>
          </div>
        </div>

        <div class="offer-list">
          <div
            v-for="application in offerCards"
            :key="application.applicationId"
            class="offer-card"
            :class="{ 'offer-highlight': isOfferPending(application) }"
          >
            <div class="card-top-row">
              <div>
                <span v-if="isOfferPending(application)" class="offer-badge">Offer Received</span>
                <h4>{{ text(application.projectTitle) }}</h4>
                <p>{{ text(application.teacherName) }}</p>
              </div>
              <span class="status" :class="isOfferPending(application) ? 'offer' : 'waiting'">
                {{ offerCardLabel(application) }}
              </span>
            </div>

            <p class="card-desc">
              {{ offerCardDescription(application) }}
            </p>

            <div class="detail-grid">
              <div class="detail-item">
                <span class="detail-label">Submitted</span>
                <strong>{{ formatDateTime(application.applyTime) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Response By</span>
                <strong>{{ formatDateTime(application.offerExpireAt) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Status</span>
                <strong>{{ phaseText(applicationPhase(application)) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Teacher</span>
                <strong>{{ text(application.teacherName) }}</strong>
              </div>
            </div>

            <div class="card-actions">
              <button v-if="isOfferPending(application)" class="ghost-btn" @click="decideOffer(application.applicationId, false)">Decline Offer</button>
              <button v-if="isOfferPending(application)" class="primary-btn" @click="decideOffer(application.applicationId, true)">Accept Offer</button>
              <button v-else class="secondary-btn" @click="fetchDashboard">View Details</button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section v-if="(dashboard.delegatedReviews || []).length" class="panel">
      <div class="panel-header">
        <div>
          <h3>Delegated Supplementary Review</h3>
          <p>You have approval rights for the projects below.</p>
        </div>
      </div>

      <div class="offer-list">
        <div v-for="project in dashboard.delegatedReviews || []" :key="project.projectCode" class="offer-card offer-highlight">
          <div class="card-top-row">
            <div>
              <span class="offer-badge">Delegated Review</span>
              <h4>{{ project.projectTitle }}</h4>
              <p>{{ project.projectCode }}</p>
            </div>
            <span class="status offer">{{ project.applications.length }} pending</span>
          </div>

          <div class="tips-list">
            <div v-for="application in project.applications" :key="application.applicationId" class="tip-card">
              <h4>{{ application.studentName }}</h4>
              <p>{{ [application.department, application.major, application.grade].filter(Boolean).join(' / ') || 'Academic profile unavailable' }}</p>
              <p>{{ application.coverLetter || 'No motivation submitted.' }}</p>
              <div class="card-actions">
                <button class="ghost-btn" @click="delegatedDecision(project.projectCode, application.applicationId, false)">Reject</button>
                <button class="primary-btn" @click="delegatedDecision(project.projectCode, application.applicationId, true)">Issue Offer</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useStudentApplications } from '@/composables/useStudentApplications'
import { useStudentDelegatedReviews } from '@/composables/useStudentDelegatedReviews'
import { formatInterviewSlot, formatInterviewSlotParts, splitReadableSlot } from './studentInterviewSlots'

const {
  applicationsData,
  fetchApplications,
  text,
  applicationPhase,
  phaseText,
  withdrawnDisplayText,
  withdrawnDisplayDescription,
  formatDateTime,
  canRespondInterview,
  hasAcceptedOffer
} = useStudentApplications()
const { delegatedReviewsData, fetchDelegatedReviews } = useStudentDelegatedReviews()
const dashboard = computed(() => ({
  ...applicationsData.value,
  delegatedReviews: delegatedReviewsData.value.delegatedReviews || []
}))
const selectedSlots = reactive({})

async function fetchDashboard() {
  await Promise.all([fetchApplications(), fetchDelegatedReviews()])
}

const interviewInvitations = computed(() => (dashboard.value.applications || []).filter((item) => applicationPhase(item) === 'INTERVIEW_INVITED'))
const scheduledInterviews = computed(() => (dashboard.value.applications || []).filter((item) => applicationPhase(item) === 'INTERVIEW_CONFIRMED'))
const offers = computed(() => (dashboard.value.applications || []).filter((item) => applicationPhase(item) === 'OFFER_SENT'))
const terminalResults = computed(() => (dashboard.value.applications || []).filter((item) => ['INTERVIEW_DECLINED', 'REJECTED', 'WITHDRAWN'].includes(applicationPhase(item))))
const interviewCards = computed(() => [...interviewInvitations.value, ...scheduledInterviews.value].slice(0, 3))
const offerCards = computed(() => [...offers.value, ...terminalResults.value].slice(0, 3))
const scheduleItems = computed(() => {
  const items = []
  for (const application of interviewInvitations.value) {
    items.push({
      title: 'Respond to invitation',
      project: text(application.projectTitle),
      time: formatInterviewSlot(currentInterviewSlot(application)),
      urgent: true
    })
  }
  for (const application of offers.value) {
    items.push({
      title: 'Review offer deadline',
      project: text(application.projectTitle),
      time: formatDateTime(application.offerExpireAt),
      urgent: false
    })
  }
  return items.slice(0, 3)
})

watch(
  () => dashboard.value.applications,
  (applications) => {
    for (const application of applications || []) {
      if (application?.applicationId && application?.interviewSlots?.length && !selectedSlots[application.applicationId]) {
        selectedSlots[application.applicationId] = application.selectedInterviewSlot || application.interviewSlots[0]
      }
    }
  },
  { immediate: true, deep: true }
)

function currentInterviewSlot(application) {
  return application.selectedInterviewSlot || selectedSlots[application.applicationId] || application.interviewSlots?.[0]
}

function interviewDate(application) {
  const slot = currentInterviewSlot(application)
  const formatted = formatDateTime(slot)
  if (formatted === '-') {
    return splitReadableSlot(slot)?.date || formatInterviewSlot(slot)
  }
  return formatted.split(' ').slice(0, 3).join(' ')
}

function interviewTime(application) {
  const slot = currentInterviewSlot(application)
  const formatted = formatDateTime(slot)
  if (formatted === '-') {
    return splitReadableSlot(slot)?.time || '-'
  }
  return formatted.split(' ').slice(-1)[0]
}

function isOfflineInterview(application) {
  return application?.interviewMode === 'offline'
}

function interviewModeText(application) {
  if (!application?.interviewMode) {
    return canRespondInterview(application) ? 'Pending choice' : 'Pending teacher confirmation'
  }
  return isOfflineInterview(application) ? 'Offline' : 'Online'
}

function interviewAccessLabel(application) {
  return isOfflineInterview(application) ? 'Location' : 'Meeting Link'
}

function interviewAccessText(application) {
  return application?.interviewLocationOrLink || 'To be confirmed'
}

function interviewAccessIsLink(application) {
  return !isOfflineInterview(application) && /^https?:\/\//i.test(application?.interviewLocationOrLink || '')
}

function isOfferPending(application) {
  return applicationPhase(application) === 'OFFER_SENT'
}

function offerCardLabel(application) {
  const phase = applicationPhase(application)
  if (phase === 'OFFER_SENT') return 'Offer Received'
  if (phase === 'INTERVIEW_DECLINED') return 'Interview Declined'
  if (phase === 'WITHDRAWN') return withdrawnDisplayText(application)
  return phaseText(phase)
}

function offerCardDescription(application) {
  const phase = applicationPhase(application)
  if (phase === 'OFFER_SENT') {
    return 'You have received an offer for this project. Please confirm before the deadline.'
  }
  if (phase === 'INTERVIEW_DECLINED') {
    return 'You declined the interview invitation. The application remains visible here for tracking.'
  }
  if (phase === 'WITHDRAWN') {
    return withdrawnDisplayDescription(application)
  }
  return 'This application has reached a final decision.'
}

async function respondInterview(applicationId, accepted, selectedSlot) {
  try {
    const response = await api.post(`/flow/student/applications/${applicationId}/interview-response`, {
      accepted,
      selectedSlot
    })
    ElMessage.success(response.data?.message || 'Interview response submitted.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Interview response failed.')
  }
}

function acceptSelectedSlot(application) {
  const selectedSlot = selectedSlots[application.applicationId]
  if (!selectedSlot) {
    ElMessage.warning('Please choose one interview slot first.')
    return
  }
  respondInterview(application.applicationId, true, selectedSlot)
}

async function decideOffer(applicationId, accepted) {
  try {
    const response = await api.post(`/flow/student/applications/${applicationId}/offer-response`, { accepted })
    ElMessage.success(response.data?.message || 'Offer decision submitted.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Offer decision failed.')
  }
}

async function delegatedDecision(projectCode, applicationId, accepted) {
  try {
    const response = await api.post('/flow/student/delegated/offers', {
      projectCode,
      offerApplicationIds: accepted ? [applicationId] : [],
      rejectApplicationIds: accepted ? [] : [applicationId]
    })
    ElMessage.success(response.data?.message || 'Delegated decision submitted.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Delegated decision failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../../../website_template/student_web/interviews-offers.css"></style>
<style scoped>
.accepted-offer-banner {
  margin-bottom: 20px;
}

.slot-picker {
  margin-top: 16px;
  display: grid;
  gap: 8px;
}

.slot-picker :deep(.el-radio-group) {
  display: grid;
  gap: 8px;
}

.slot-picker :deep(.el-radio) {
  align-items: flex-start;
  height: auto;
  margin-right: 0;
  white-space: normal;
  width: 100%;
}

.slot-picker :deep(.el-radio__label) {
  line-height: 1.45;
  overflow-wrap: anywhere;
  min-width: 0;
  white-space: normal;
  width: 100%;
}

.slot-option-text {
  display: flex;
  align-items: baseline;
  gap: 8px;
  flex-wrap: wrap;
  min-width: 0;
}

.slot-option-text strong {
  color: #28305f;
}

.detail-link {
  color: #3366cc;
  font-weight: 600;
  text-decoration: none;
  word-break: break-all;
}

.detail-link:hover {
  text-decoration: underline;
}
</style>
