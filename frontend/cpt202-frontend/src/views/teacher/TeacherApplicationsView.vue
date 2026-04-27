<template>
  <section class="page-wrap">
    <section class="page-hero">
      <div>
        <p class="eyebrow">Applications</p>
        <h2>Application Center</h2>
        <p class="subcopy">Handle applications here, then jump to dedicated publish, interview, and candidate pages.</p>
      </div>

      <div class="hero-side">
        <div v-if="dashboard.policy?.blindRecruiting" class="status-pill">Blind Recruiting On</div>
        <div v-if="dashboard.policy?.secondRoundEnabled" class="status-pill soft">Second Round Enabled</div>
        <el-button plain @click="fetchDashboard">Refresh</el-button>
      </div>
    </section>

    <section class="action-strip">
      <el-button type="primary" @click="router.push('/teacher/applications/publish')">Publish Project</el-button>
      <el-button plain :disabled="!selectedRows.length" @click="openInterviewPage">Interview</el-button>
      <el-button plain @click="exportAdmittedStudents">Export Admitted Students</el-button>
    </section>

    <section class="capsule-rail">
      <button
        type="button"
        class="project-chip"
        :class="{ active: !activeProjectCode }"
        @click="setProjectFilter('')"
      >
        All Applications
      </button>

      <button
        v-for="project in dashboard.projects || []"
        :key="project.projectCode"
        type="button"
        class="project-chip"
        :class="{ active: activeProjectCode === project.projectCode }"
        @click="setProjectFilter(project.projectCode)"
      >
        {{ project.title || project.projectCode }}
      </button>
    </section>

    <section v-if="hasUnknownProjectCode" class="warning-card">
      <p>The requested project could not be located. The filter came from the legacy `/teacher/projects` entry.</p>
      <el-button plain @click="setProjectFilter('')">Show All Applications</el-button>
    </section>

    <section class="summary-strip">
      <article class="mini-stat">
        <span>Pending</span>
        <strong>{{ pendingCount }}</strong>
      </article>
      <article class="mini-stat">
        <span>Accepted / Offer Sent</span>
        <strong>{{ admittedCount }}</strong>
      </article>
      <article class="mini-stat">
        <span>Closed</span>
        <strong>{{ terminalCount }}</strong>
      </article>
      <article class="mini-stat">
        <span>Current View</span>
        <strong>{{ activeProjectLabel }}</strong>
      </article>
    </section>

    <section v-if="activeProject" class="project-status-card">
      <div class="section-head">
        <div>
          <h3>{{ activeProject.title }}</h3>
          <p>{{ activeProject.projectCode }} · Project status moved here from the legacy Project Hall.</p>
        </div>
        <div class="project-actions">
          <el-button plain @click="openProjectDetail">View Project Detail</el-button>
        </div>
      </div>

      <div class="metric-grid">
        <div class="metric-card">
          <span>Capacity</span>
          <strong>{{ activeProject.capacity }}</strong>
        </div>
        <div class="metric-card">
          <span>Current Members</span>
          <strong>{{ activeProject.currentMembers }}</strong>
        </div>
        <div class="metric-card">
          <span>Offers Issued / Limit</span>
          <strong>{{ activeProject.activeOfferCount }} / {{ activeProject.offerLimit }}</strong>
        </div>
      </div>

      <div class="control-grid">
        <article class="control-card">
          <h4>Second Round</h4>
          <p v-if="dashboard.policy?.secondRoundEnabled && activeProject.currentMembers < activeProject.capacity">
            This project is currently eligible for second-round recruiting.
          </p>
          <p v-else>
            If the project still has vacancies, submit a second-round request to admin first.
          </p>

          <el-button
            plain
            :disabled="activeProject.currentMembers >= activeProject.capacity || activeProject.secondRoundRequested"
            @click="requestSecondRound"
          >
            {{ activeProject.secondRoundRequested ? 'Second-Round Request Sent' : 'Request Second Round' }}
          </el-button>
        </article>

        <article class="control-card">
          <h4>Reviewer Delegation</h4>
          <p v-if="!dashboard.policy?.secondRoundEnabled" class="muted">
            Reviewer delegation becomes editable only after second-round policy is enabled.
          </p>

          <el-select
            v-if="dashboard.policy?.secondRoundEnabled"
            v-model="delegateDrafts[activeProject.projectCode]"
            clearable
            placeholder="Delegate reviewer"
            @change="delegateReviewer"
          >
            <el-option
              v-for="option in activeProject.reviewerOptions || []"
              :key="option.accountId"
              :label="option.displayName"
              :value="option.accountId"
            />
          </el-select>

          <p v-if="activeProject.delegatedReviewerName" class="delegate-copy">
            Current delegated reviewer: {{ activeProject.delegatedReviewerName }}
          </p>
        </article>
      </div>
    </section>

    <section class="card-panel table-card">
      <div class="section-head compact">
        <div>
          <h3>Applications</h3>
          <p>Use the candidate page for resume preview and the interview page for schedule actions.</p>
        </div>
      </div>

      <div class="table-toolbar">
        <div class="table-toolbar-left">
          <el-checkbox v-model="checkAllVisible" @change="toggleSelectAll">
            Select All in Current View
          </el-checkbox>
          <span class="selected-inline">Selected {{ selectedRows.length }} candidate(s)</span>
        </div>

        <div class="table-toolbar-actions">
          <el-button plain :disabled="!selectedRows.length" @click="openInterviewPage">Interview</el-button>
          <el-button type="success" plain :disabled="!selectedRows.length" @click="batchOffer">Offer</el-button>
          <el-button type="danger" plain :disabled="!selectedRows.length" @click="batchReject">Reject</el-button>
        </div>
      </div>

      <div v-if="!filteredApplications.length" class="empty-lite large">
        No applications match the current view.
      </div>

      <div v-else class="table-wrap">
        <table class="app-table">
          <thead>
            <tr>
              <th class="w-check"></th>
              <th>Candidate</th>
              <th>Project</th>
              <th>Major / Grade</th>
              <th>Status</th>
              <th class="align-right">Actions</th>
            </tr>
          </thead>

          <tbody>
            <tr v-for="application in filteredApplications" :key="application.applicationId">
              <td>
                <el-checkbox
                  :model-value="selectedIds.includes(application.applicationId)"
                  @change="toggleSelectOne(application)"
                />
              </td>

              <td>
                <div class="student-cell">
                  <div class="avatar">
                    {{ (application.student?.name || '匿').slice(0, 1) }}
                  </div>
                  <div>
                    <strong>{{ maskName(application) }}</strong>
                    <p>{{ application.student?.studentId || application.student?.id || '-' }}</p>
                  </div>
                </div>
              </td>

              <td>
                <span class="project-tag">{{ application.projectTitle || application.projectCode || 'Untitled Project' }}</span>
              </td>

              <td>
                <div class="meta-stack">
                  <span>{{ academicLine(application.student) }}</span>
                  <span class="skill-chip" v-if="joinList(application.student?.skills)">
                    {{ joinList(application.student?.skills) }}
                  </span>
                </div>
              </td>

              <td>
                <el-tag :type="statusType(application)" effect="plain">
                  {{ displayStatus(application) }}
                </el-tag>
              </td>

              <td class="align-right">
                <div class="row-actions">
                  <el-button plain @click="openCandidateProfile(application)">Profile</el-button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '@/lib/api'
import { applicationPhaseText, deriveApplicationPhase } from '@/composables/studentFlowShared'

const route = useRoute()
const router = useRouter()
const dashboard = ref({})
const selectedIds = ref([])
const checkAllVisible = ref(false)
const delegateDrafts = reactive({})

const activeProjectCode = computed(() => {
  return typeof route.query.projectCode === 'string' ? route.query.projectCode.trim() : ''
})

const activeProject = computed(() => {
  return (dashboard.value.projects || []).find((item) => item.projectCode === activeProjectCode.value) || null
})

const hasUnknownProjectCode = computed(() => !!activeProjectCode.value && !activeProject.value)
const allApplications = computed(() => dashboard.value.applications || [])
const rawApplications = computed(() =>
  allApplications.value.filter((application) => isVisibleInProcessingList(application))
)

const filteredApplications = computed(() => {
  if (!activeProjectCode.value) {
    return rawApplications.value
  }
  return rawApplications.value.filter((application) => application.projectCode === activeProjectCode.value)
})

const selectedRows = computed(() =>
  filteredApplications.value.filter((item) => selectedIds.value.includes(item.applicationId))
)

const pendingCount = computed(() =>
  rawApplications.value.filter((item) => deriveApplicationPhase(item) === 'SUBMITTED').length
)

const terminalCount = computed(() =>
  allApplications.value.filter((item) => ['REJECTED', 'WITHDRAWN'].includes(deriveApplicationPhase(item))).length
)

const admittedCount = computed(() =>
  allApplications.value.filter((item) =>
    ['ACCEPTED', 'OFFER_SENT'].includes(deriveApplicationPhase(item))
  ).length
)

const activeProjectLabel = computed(() => {
  if (!activeProjectCode.value) return 'All Applications'
  return activeProject.value?.title || activeProjectCode.value
})

watch(filteredApplications, () => {
  const visibleIds = filteredApplications.value.map((item) => item.applicationId)
  selectedIds.value = selectedIds.value.filter((id) => visibleIds.includes(id))
  checkAllVisible.value = !!visibleIds.length && visibleIds.every((id) => selectedIds.value.includes(id))
})

async function fetchDashboard() {
  try {
    const response = await api.get('/flow/teacher/dashboard')
    dashboard.value = response.data?.data || {}
    for (const project of dashboard.value.projects || []) {
      delegateDrafts[project.projectCode] = project.delegatedReviewerAccountId || null
    }
  } catch (error) {
    dashboard.value = {}
    ElMessage.error(error.response?.data?.message || 'Failed to load applications.')
  }
}

function setProjectFilter(projectCode) {
  router.push({
    name: 'teacher-applications',
    query: projectCode ? { projectCode } : {}
  })
}

function toggleSelectAll(value) {
  if (value) {
    selectedIds.value = filteredApplications.value.map((item) => item.applicationId)
  } else {
    selectedIds.value = []
  }
}

function toggleSelectOne(application) {
  const id = application.applicationId
  if (selectedIds.value.includes(id)) {
    selectedIds.value = selectedIds.value.filter((item) => item !== id)
  } else {
    selectedIds.value = [...selectedIds.value, id]
  }

  const visibleIds = filteredApplications.value.map((item) => item.applicationId)
  checkAllVisible.value = !!visibleIds.length && visibleIds.every((item) => selectedIds.value.includes(item))
}

function joinList(values) {
  return (values || []).filter(Boolean).join('、')
}

function maskName(application) {
  if (dashboard.value?.policy?.blindRecruiting) {
    return `候选人 ${application.applicationId}`
  }
  return application.student?.name || '匿名候选人'
}

function academicLine(student = {}) {
  if (dashboard.value?.policy?.blindRecruiting) {
    return '盲审模式下已隐藏'
  }
  return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || '信息缺失'
}

function statusType(application) {
  const phase = deriveApplicationPhase(application)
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

function isVisibleInProcessingList(application) {
  if (!application) return false
  if (typeof application.visibleInProcessingList === 'boolean') {
    return application.visibleInProcessingList
  }
  return ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(
    deriveApplicationPhase(application)
  )
}

function openInterviewPage() {
  if (!selectedRows.value.length) {
    ElMessage.warning('Please select at least one candidate first.')
    return
  }

  router.push({
    name: 'teacher-application-interview',
    query: {
      applicationIds: selectedRows.value.map((item) => item.applicationId).join(','),
      ...(activeProjectCode.value ? { projectCode: activeProjectCode.value } : {})
    }
  })
}

function openCandidateProfile(application) {
  router.push({
    name: 'teacher-application-candidate',
    params: { applicationId: String(application.applicationId) },
    query: application.projectCode ? { projectCode: application.projectCode } : {}
  })
}

function openProjectDetail() {
  if (!activeProject.value) {
    return
  }
  router.push({
    name: 'teacher-project-detail',
    params: { projectCode: activeProject.value.projectCode }
  })
}

async function requestSecondRound() {
  if (!activeProject.value) {
    return
  }

  try {
    const response = await api.post(`/flow/teacher/projects/${activeProject.value.projectCode}/second-round-request`)
    ElMessage.success(response.data?.message || 'Second-round request submitted.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to submit second-round request.')
  }
}

async function delegateReviewer() {
  if (!activeProject.value) {
    return
  }

  try {
    const response = await api.post(`/flow/teacher/projects/${activeProject.value.projectCode}/delegate`, {
      delegateAccountId: delegateDrafts[activeProject.value.projectCode] || null
    })
    ElMessage.success(response.data?.message || 'Reviewer delegation updated.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to update reviewer delegation.')
  }
}

async function executeGroupedProjectAction(actionType, successMessageTemplate) {
  if (!selectedRows.value.length) {
    ElMessage.warning('Please select at least one candidate first.')
    return
  }

  const grouped = {}
  selectedRows.value.forEach((application) => {
    if (!grouped[application.projectCode]) {
      grouped[application.projectCode] = []
    }
    grouped[application.projectCode].push(application.applicationId)
  })

  try {
    await Promise.all(
      Object.entries(grouped).map(([projectCode, ids]) => {
        const payload = { projectCode }
        payload[actionType] = ids
        return api.post('/flow/teacher/offers', payload)
      })
    )
    ElMessage.success(successMessageTemplate.replace('{count}', String(selectedRows.value.length)))
    selectedIds.value = []
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Batch action failed.')
  }
}

async function batchOffer() {
  await executeGroupedProjectAction('offerApplicationIds', 'Issued offers to {count} candidate(s).')
}

async function batchReject() {
  await executeGroupedProjectAction('rejectApplicationIds', 'Rejected {count} candidate(s).')
}

function exportAdmittedStudents() {
  const admitted = allApplications.value.filter((item) =>
    ['ACCEPTED', 'PROVISIONAL_ACCEPTED'].includes(item.status)
  )

  if (!admitted.length) {
    ElMessage.warning('There are no admitted students to export in the current data set.')
    return
  }

  const rows = admitted.map((item) => ({
    Name: item.student?.name || '匿名候选人',
    StudentId: item.student?.studentId || item.student?.id || '-',
    Major: item.student?.major || '-',
    Status: displayStatus(item.status)
  }))

  ElMessageBox.alert(
    rows.map((row) => `${row.Name} | ${row.StudentId} | ${row.Major} | ${row.Status}`).join('<br>'),
    'Mock Export',
    {
      dangerouslyUseHTMLString: true,
      confirmButtonText: 'Close'
    }
  )
}

onMounted(fetchDashboard)
</script>

<style scoped>
.page-wrap {
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --surface-muted: #efedf0;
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

.page-hero,
.card-panel,
.summary-strip,
.action-strip,
.project-status-card,
.warning-card {
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
  box-shadow: var(--shadow-soft);
}

.page-hero,
.action-strip,
.project-status-card,
.card-panel,
.warning-card {
  padding: 22px;
}

.page-hero {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.action-strip {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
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
h4,
p {
  margin: 0;
}

.subcopy,
.muted,
.section-head p {
  color: var(--text-muted);
  line-height: 1.7;
}

.hero-side,
.project-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.status-pill {
  height: 38px;
  padding: 0 14px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary);
  display: inline-flex;
  align-items: center;
  font-weight: 700;
}

.status-pill.soft {
  background: var(--surface-soft);
  color: var(--text-muted);
}

.capsule-rail {
  display: flex;
  gap: 8px;
  padding: 6px;
  border: 1px solid rgba(0, 0, 0, 0.04);
  border-radius: 999px;
  background: #f3f3f5;
  overflow-x: auto;
  scrollbar-width: none;
}

.capsule-rail::-webkit-scrollbar {
  display: none;
}

.project-chip {
  border: none;
  background: transparent;
  color: #6d7384;
  border-radius: 999px;
  padding: 10px 18px;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  transition: 0.2s ease;
  white-space: nowrap;
}

.project-chip.active {
  background: #ffffff;
  color: #ff6b57;
  box-shadow: 0 4px 12px rgba(255, 107, 87, 0.1), 0 1px 3px rgba(0, 0, 0, 0.05);
}

.summary-strip {
  padding: 16px;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.mini-stat,
.metric-card,
.control-card {
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface);
  padding: 14px 16px;
  display: grid;
  gap: 8px;
}

.mini-stat span,
.metric-card span {
  color: var(--text-muted);
  font-weight: 700;
  font-size: 13px;
}

.mini-stat strong,
.metric-card strong {
  color: var(--text-strong);
  font-size: 24px;
}

.section-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.section-head.compact {
  border-bottom: 1px solid var(--border);
  padding-bottom: 12px;
}

.metric-grid,
.control-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-top: 18px;
}

.control-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.delegate-copy {
  color: var(--text-muted);
}

.warning-card {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  background: linear-gradient(180deg, #fffaf2 0%, #fff 100%);
}

.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 14px 0 18px;
  border-bottom: 1px solid var(--border);
  margin-bottom: 6px;
  flex-wrap: wrap;
}

.table-toolbar-left,
.table-toolbar-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.selected-inline {
  color: var(--text-muted);
  font-size: 14px;
  font-weight: 700;
}

.table-wrap {
  overflow-x: auto;
}

.app-table {
  width: 100%;
  border-collapse: collapse;
}

.app-table th,
.app-table td {
  border-bottom: 1px solid var(--border);
  padding: 15px 12px;
  text-align: left;
  vertical-align: middle;
}

.app-table th {
  background: var(--surface-soft);
  color: var(--text-soft);
  font-size: 13px;
  font-weight: 800;
}

.w-check {
  width: 54px;
}

.align-right {
  text-align: right !important;
}

.student-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.student-cell strong {
  color: var(--text-strong);
}

.student-cell p {
  color: var(--text-muted);
}

.avatar {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: var(--surface-soft);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.project-tag,
.skill-chip {
  display: inline-flex;
  align-items: center;
  width: fit-content;
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 12px;
  font-weight: 700;
}

.project-tag {
  background: var(--surface-soft);
  border: 1px solid var(--border);
  color: var(--text-main);
}

.meta-stack {
  display: grid;
  gap: 8px;
}

.meta-stack > span:first-child {
  color: var(--text-muted);
}

.skill-chip {
  background: var(--primary-soft);
  color: var(--primary);
}

.row-actions {
  display: flex;
  justify-content: flex-end;
}

.empty-lite {
  border: 1px dashed var(--border-strong);
  border-radius: 18px;
  padding: 18px;
  background: var(--surface-soft);
  color: var(--text-soft);
  text-align: center;
}

.empty-lite.large {
  padding: 32px 16px;
}

@media (max-width: 1180px) {
  .summary-strip,
  .metric-grid,
  .control-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 860px) {
  .page-hero,
  .section-head,
  .warning-card {
    flex-direction: column;
    align-items: stretch;
  }
}

@media (max-width: 720px) {
  .action-strip,
  .table-toolbar,
  .table-toolbar-left,
  .table-toolbar-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .app-table th,
  .app-table td {
    white-space: nowrap;
  }
}
</style>
