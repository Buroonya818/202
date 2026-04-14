<template>
  <section>
    <section class="overview-grid">
      <div class="stat-card soft-peach">
        <h3>面试邀请</h3>
        <div class="stat-number">{{ interviewInvitations.length }}</div>
        <p>{{ interviewInvitations.length }} 个面试待回复</p>
      </div>
      <div class="stat-card soft-blue">
        <h3>已确认面试</h3>
        <div class="stat-number">{{ scheduledInterviews.length }}</div>
        <p>已确认的面试安排</p>
      </div>
      <div class="stat-card soft-purple">
        <h3>收到 Offer</h3>
        <div class="stat-number">{{ offers.length }}</div>
        <p>{{ offers.length }} 个 Offer 等待处理</p>
      </div>
      <div class="activity-card">
        <h3>状态概览</h3>
        <div class="activity-body">
          <p><strong>待回复面试：</strong> {{ interviewInvitations.length }}</p>
          <p><strong>已确认面试：</strong> {{ scheduledInterviews.length }}</p>
          <p><strong>待处理 Offer：</strong> {{ offers.length }}</p>
          <p><strong>其他结果：</strong> {{ waitingList.length }}</p>
        </div>
        <button class="primary-btn" @click="fetchDashboard">刷新时间线</button>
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
          <div v-for="application in interviewCards" :key="application.applicationId" class="interview-card" :class="{ 'highlight-card': canRespondInterview(application) }">
            <div class="card-top-row">
              <div>
                <span v-if="canRespondInterview(application)" class="badge">Action Required</span>
                <h4>{{ text(application.projectTitle) }}</h4>
                <p>{{ text(application.teacherName) }}</p>
              </div>
              <span class="status" :class="canRespondInterview(application) ? 'interview' : 'scheduled'">
                {{ canRespondInterview(application) ? 'Interview' : 'Scheduled' }}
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
                <strong>{{ canRespondInterview(application) ? 'Choose Slot' : 'Confirmed' }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Deadline</span>
                <strong>{{ interviewDate(application) }}</strong>
              </div>
            </div>

            <div v-if="canRespondInterview(application)" class="slot-picker">
              <label class="detail-label">Available Slots</label>
              <el-radio-group v-model="selectedSlots[application.applicationId]">
                <el-radio v-for="slot in application.interviewSlots || []" :key="slot" :value="slot">
                  {{ formatDateTime(slot) }}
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
            <h3>Offers & Waiting List</h3>
            <p>Track final decisions and respond before deadlines.</p>
          </div>
        </div>

        <div class="offer-list">
          <div v-for="application in offerCards" :key="application.applicationId" class="offer-card" :class="{ 'offer-highlight': application.status === 'PROVISIONAL_ACCEPTED' }">
            <div class="card-top-row">
              <div>
                <span v-if="application.status === 'PROVISIONAL_ACCEPTED'" class="offer-badge">Offer Received</span>
                <h4>{{ text(application.projectTitle) }}</h4>
                <p>{{ text(application.teacherName) }}</p>
              </div>
              <span class="status" :class="application.status === 'PROVISIONAL_ACCEPTED' ? 'offer' : 'waiting'">
                {{ application.status === 'PROVISIONAL_ACCEPTED' ? 'Offer' : 'Waiting List' }}
              </span>
            </div>

            <p class="card-desc">
              {{
                application.status === 'PROVISIONAL_ACCEPTED'
                  ? 'You have received an offer for this project. Please confirm before the deadline.'
                  : 'Your application is still under review and remains on the waiting list.'
              }}
            </p>

            <div class="detail-grid">
              <div class="detail-item">
                <span class="detail-label">Offer Date</span>
                <strong>{{ formatDateTime(application.applyTime) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Response By</span>
                <strong>{{ formatDateTime(application.offerExpireAt) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Status</span>
                <strong>{{ statusText(application.status) }}</strong>
              </div>
              <div class="detail-item">
                <span class="detail-label">Teacher</span>
                <strong>{{ text(application.teacherName) }}</strong>
              </div>
            </div>

            <div class="card-actions">
              <button v-if="application.status === 'PROVISIONAL_ACCEPTED'" class="ghost-btn" @click="decideOffer(application.applicationId, false)">Decline Offer</button>
              <button v-if="application.status === 'PROVISIONAL_ACCEPTED'" class="primary-btn" @click="decideOffer(application.applicationId, true)">Accept Offer</button>
              <button v-else class="secondary-btn" @click="fetchDashboard">View Details</button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section v-if="(dashboard.delegatedReviews || []).length" class="panel">
      <div class="panel-header">
        <div>
          <h3>Delegated Second-Round Review</h3>
          <p>You have been delegated approval rights for the projects below.</p>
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
                <button class="primary-btn" @click="delegatedDecision(project.projectCode, application.applicationId, true)">Issue final offer</button>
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
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const { dashboard, fetchDashboard, text, formatDateTime, canRespondInterview, statusText } = useStudentDashboard()
const selectedSlots = reactive({})

const interviewInvitations = computed(() => (dashboard.value.applications || []).filter(canRespondInterview))
const scheduledInterviews = computed(() => (dashboard.value.applications || []).filter((item) => item.interviewAccepted === true))
const offers = computed(() => (dashboard.value.applications || []).filter((item) => item.status === 'PROVISIONAL_ACCEPTED'))
const waitingList = computed(() => (dashboard.value.applications || []).filter((item) => item.status === 'REJECTED' || item.status === 'WITHDRAWN'))
const interviewCards = computed(() => [...interviewInvitations.value, ...scheduledInterviews.value].slice(0, 3))
const offerCards = computed(() => [...offers.value, ...waitingList.value].slice(0, 3))
const scheduleItems = computed(() => {
  const items = []
  for (const application of interviewInvitations.value) {
    items.push({
      title: 'Respond to invitation',
      project: text(application.projectTitle),
      time: selectedSlots[application.applicationId] ? formatDateTime(selectedSlots[application.applicationId]) : interviewDate(application),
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

function interviewDate(application) {
  const slot = application.selectedInterviewSlot || selectedSlots[application.applicationId] || application.interviewSlots?.[0]
  return formatDateTime(slot).split(' ').slice(0, 3).join(' ')
}

function interviewTime(application) {
  const slot = application.selectedInterviewSlot || selectedSlots[application.applicationId] || application.interviewSlots?.[0]
  return formatDateTime(slot).split(' ').slice(-1)[0]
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

<style scoped src="../../website_template/student_web/interviews-offers.css"></style>
<style scoped>
.slot-picker {
  margin-top: 16px;
  display: grid;
  gap: 8px;
}

.slot-picker :deep(.el-radio-group) {
  display: grid;
  gap: 8px;
}
</style>
