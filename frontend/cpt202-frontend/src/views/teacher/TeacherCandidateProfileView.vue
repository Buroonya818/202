<template>
  <section class="page-wrap">
    <section v-if="loading" class="state-card">
      <p>Loading candidate profile...</p>
    </section>

    <section v-else-if="!application" class="state-card">
      <p>Candidate profile not found.</p>
      <el-button type="primary" @click="goBack">Back to Applications</el-button>
    </section>

    <template v-else>
      <section class="hero-card">
        <div>
          <p class="eyebrow">Candidate Profile</p>
          <h2>{{ maskName(application) }}</h2>
          <p class="muted">{{ application.projectTitle || application.projectCode }}</p>
        </div>

        <div class="hero-actions">
          <el-button plain @click="goBack">Back</el-button>
          <el-button
            type="primary"
            plain
            :disabled="!canContinueProcessing(application)"
            @click="openInterview"
          >
            Interview
          </el-button>
          <el-button
            type="danger"
            plain
            :disabled="!canContinueProcessing(application)"
            @click="submitDecision('reject')"
          >
            Reject
          </el-button>
          <el-button
            type="success"
            :disabled="!canContinueProcessing(application)"
            @click="submitDecision('offer')"
          >
            Offer
          </el-button>
        </div>
      </section>

      <section class="profile-grid">
        <div class="profile-left">
          <article class="profile-card identity-card">
            <div class="identity-avatar">
              {{ (application.student?.name || '匿').slice(0, 1) }}
            </div>
            <div>
              <h3>{{ maskName(application) }}</h3>
              <p>{{ academicLine(application.student) }}</p>
              <span class="identity-chip">
                {{ joinList(application.student?.skills) || '暂无技能标签' }}
              </span>
            </div>
          </article>

          <article class="profile-card">
            <div class="status-row">
              <strong>Status</strong>
              <el-tag :type="statusType(application)" effect="plain">
                {{ displayStatus(application) }}
              </el-tag>
            </div>
          </article>

          <article v-if="canAssignRole(application)" class="profile-card">
            <h3>Assigned Role</h3>
            <p class="muted">Only provisional or accepted applications can be assigned to a member role.</p>
            <el-select v-model="roleDraft" placeholder="Select role" @change="assignRole">
              <el-option label="Member" value="MEMBER" />
              <el-option label="Group Leader" value="GROUP_LEADER" />
            </el-select>
          </article>

          <article v-if="hasInterviewSchedule(application)" class="profile-card">
            <h3>Interview Schedule</h3>
            <div class="profile-meta-list">
              <p><strong>Mode:</strong> {{ interviewModeLabel(application) }}</p>
              <p v-if="application.interviewLocationOrLink">
                <strong>{{ application.interviewMode === 'offline' ? 'Location' : 'Link' }}:</strong>
                {{ application.interviewLocationOrLink }}
              </p>
              <p v-if="application.interviewSlots?.length">
                <strong>Slots:</strong> {{ application.interviewSlots.join(' / ') }}
              </p>
            </div>
          </article>

          <article class="profile-card">
            <h3>Self Introduction</h3>
            <p>{{ application.student?.selfIntroduction || application.coverLetter || '暂无自我介绍。' }}</p>
          </article>

          <article class="profile-card">
            <h3>Application Motivation</h3>
            <p>{{ application.coverLetter || '暂无申请理由。' }}</p>
          </article>

          <article class="profile-card">
            <h3>Additional Question Answers</h3>
            <div class="qa-list">
              <div v-for="(item, index) in profileAnswers(application)" :key="index" class="qa-item">
                <strong>{{ item.question }}</strong>
                <p>{{ item.answer }}</p>
              </div>
              <div v-if="!profileAnswers(application).length" class="empty-lite">
                当前没有附加问题回答。
              </div>
            </div>
          </article>
        </div>

        <div class="profile-right">
          <div class="resume-head">
            <strong>{{ resumeFileName(application.selectedResumeUrl) }}</strong>
            <span>PDF Preview</span>
          </div>

          <div class="resume-body">
            <iframe
              v-if="hasPdfResume"
              :src="previewResumeUrl"
              title="Candidate Resume Preview"
              class="resume-frame"
            ></iframe>

            <div v-else class="resume-empty">
              没有查找到学生的简历
            </div>
          </div>
        </div>
      </section>
    </template>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { applicationPhaseText, deriveApplicationPhase } from '@/composables/studentFlowShared'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const dashboard = ref({})
const application = ref(null)
const roleDraft = ref('MEMBER')

const activeProjectCode = computed(() => {
  if (typeof route.query.projectCode === 'string' && route.query.projectCode.trim()) {
    return route.query.projectCode.trim()
  }
  return application.value?.projectCode || ''
})

const hasPdfResume = computed(() => /\.pdf(?:$|[?#])/i.test(String(application.value?.selectedResumeUrl || '')))
const previewResumeUrl = computed(() => {
  if (!hasPdfResume.value) {
    return ''
  }
  const url = String(application.value?.selectedResumeUrl || '')
  return url.includes('#') ? `${url}&toolbar=0` : `${url}#toolbar=0`
})

function joinList(values) {
  return (values || []).filter(Boolean).join('、')
}

function maskName(applicationItem) {
  if (dashboard.value?.policy?.blindRecruiting) {
    return `候选人 ${applicationItem.applicationId}`
  }
  return applicationItem.student?.name || '匿名候选人'
}

function academicLine(student = {}) {
  if (dashboard.value?.policy?.blindRecruiting) {
    return '盲审模式下已隐藏'
  }
  return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || '信息缺失'
}

function statusType(applicationItem) {
  const phase = deriveApplicationPhase(applicationItem)
  if (phase === 'ACCEPTED') return 'success'
  if (phase === 'OFFER_SENT') return 'warning'
  if (['REJECTED', 'WITHDRAWN'].includes(phase)) return 'danger'
  return 'info'
}

function displayStatus(status) {
  if (status && typeof status === 'object') {
    return applicationPhaseText(deriveApplicationPhase(status))
  }
  const map = {
    PENDING: 'Pending',
    PROVISIONAL_ACCEPTED: 'Provisional Offer',
    ACCEPTED: 'Accepted',
    REJECTED: 'Rejected',
    WITHDRAWN: 'Withdrawn'
  }
  return map[status] || applicationPhaseText(status)
}

function canAssignRole(applicationItem) {
  return ['PROVISIONAL_ACCEPTED', 'ACCEPTED'].includes(applicationItem?.status)
}

function isVisibleInProcessingList(applicationItem) {
  if (!applicationItem) return false
  if (typeof applicationItem.visibleInProcessingList === 'boolean') {
    return applicationItem.visibleInProcessingList
  }
  return ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(
    deriveApplicationPhase(applicationItem)
  )
}

function canContinueProcessing(applicationItem) {
  return isVisibleInProcessingList(applicationItem)
}

function hasInterviewSchedule(applicationItem) {
  return !!(
    applicationItem?.interviewMode ||
    applicationItem?.interviewLocationOrLink ||
    applicationItem?.interviewSlots?.length
  )
}

function interviewModeLabel(applicationItem) {
  return applicationItem?.interviewMode === 'offline' ? 'Offline Interview' : 'Online Interview'
}

function profileAnswers(applicationItem) {
  const raw = applicationItem.additionalQuestionAnswers || applicationItem.extraAnswers || []
  return Array.isArray(raw) ? raw : []
}

function resumeFileName(url) {
  if (!url) return 'Resume Preview'
  return String(url).split('/').pop()
}

async function fetchDashboard() {
  loading.value = true
  try {
    const response = await api.get('/flow/teacher/dashboard')
    dashboard.value = response.data?.data || {}
    application.value = (dashboard.value.applications || []).find(
      (item) => String(item.applicationId) === String(route.params.applicationId)
    ) || null
    roleDraft.value = application.value?.assignedRole || 'MEMBER'
  } catch (error) {
    dashboard.value = {}
    application.value = null
    ElMessage.error(error.response?.data?.message || 'Failed to load candidate profile.')
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.push({
    name: 'teacher-applications',
    query: activeProjectCode.value ? { projectCode: activeProjectCode.value } : {}
  })
}

function openInterview() {
  if (!application.value) {
    return
  }
  router.push({
    name: 'teacher-application-interview',
    query: {
      applicationId: String(application.value.applicationId),
      ...(activeProjectCode.value ? { projectCode: activeProjectCode.value } : {}),
      returnTarget: 'candidate'
    }
  })
}

async function submitDecision(decision) {
  if (!application.value) {
    return
  }

  try {
    const payload = { projectCode: application.value.projectCode }
    if (decision === 'offer') payload.offerApplicationIds = [application.value.applicationId]
    if (decision === 'reject') payload.rejectApplicationIds = [application.value.applicationId]

    const response = await api.post('/flow/teacher/offers', payload)
    ElMessage.success(response.data?.message || 'Decision saved.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to save decision.')
  }
}

async function assignRole() {
  if (!application.value) {
    return
  }

  try {
    const response = await api.post(`/flow/teacher/applications/${application.value.applicationId}/role`, {
      role: roleDraft.value || 'MEMBER'
    })
    ElMessage.success(response.data?.message || 'Assigned role updated.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to assign role.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.page-wrap {
  display: grid;
  gap: 18px;
}

.hero-card,
.profile-card,
.profile-right,
.state-card {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
}

.hero-card,
.state-card {
  padding: 22px;
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.eyebrow {
  margin: 0 0 8px;
  color: #c98a4b;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

h2,
h3,
p {
  margin: 0;
}

.muted {
  color: #7d8198;
}

.profile-grid {
  display: grid;
  grid-template-columns: 0.95fr 1.05fr;
  gap: 18px;
}

.profile-left {
  display: grid;
  gap: 16px;
}

.profile-card {
  padding: 18px;
  display: grid;
  gap: 12px;
}

.identity-card {
  grid-template-columns: auto 1fr;
  align-items: center;
  gap: 16px;
}

.identity-avatar {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  background: #f7f2ea;
  color: #7a6856;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  font-weight: 800;
}

.identity-chip {
  display: inline-flex;
  width: fit-content;
  border-radius: 999px;
  padding: 6px 10px;
  background: #efe5d8;
  color: #7a6856;
  font-size: 12px;
  font-weight: 700;
}

.status-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.profile-meta-list,
.qa-list {
  display: grid;
  gap: 10px;
}

.qa-item {
  border: 1px solid #ececf2;
  border-radius: 16px;
  padding: 12px;
  display: grid;
  gap: 6px;
}

.profile-right {
  overflow: hidden;
  display: grid;
  grid-template-rows: auto 1fr;
  background: #faf8f5;
}

.resume-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 18px;
  border-bottom: 1px solid #ececf2;
  background: #f2eee8;
}

.resume-body {
  padding: 18px;
  min-height: 720px;
}

.resume-frame {
  width: 100%;
  height: 100%;
  min-height: 680px;
  border: none;
  border-radius: 18px;
  background: #fff;
}

.resume-empty {
  min-height: 680px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed #d9cdbd;
  border-radius: 18px;
  background: #fff;
  color: #7d8198;
  text-align: center;
  padding: 24px;
}

.empty-lite {
  border: 1px dashed #d9cdbd;
  border-radius: 18px;
  padding: 18px;
  background: #faf8f5;
  color: #7d8198;
  text-align: center;
}

@media (max-width: 1080px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .hero-card,
  .hero-actions,
  .identity-card,
  .status-row {
    flex-direction: column;
    align-items: stretch;
  }

  .hero-actions {
    justify-content: flex-start;
  }

  .identity-card {
    display: flex;
  }
}
</style>
