<template>
  <section class="page-wrap">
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

      <button
        type="button"
        class="project-chip publish-project-chip"
        @click="router.push('/teacher/applications/publish')"
      >
        + Publish Project
      </button>
    </section>
    
    <section v-if="secondRoundEnabled" class="phase-banner">
      <el-alert
        title="Supplementary Round has begun."
        type="warning"
        show-icon
        :closable="false"
      />
    </section>

    <section v-if="activeProject" class="project-context-inline">
      <div class="project-info">
        <h3>{{ activeProject.title }}</h3>
        <span>{{ activeProject.projectCode }}</span>
      </div>

      <button class="view-project-link" @click="openProjectDetail">
        View Details
      </button>
    </section>

    <section v-if="hasUnknownProjectCode" class="warning-card">
      <p>The requested project could not be located. The filter came from the legacy `/teacher/projects` entry.</p>
      <el-button plain @click="setProjectFilter('')">Show All Applications</el-button>
    </section>

    <section v-if="activeProject" class="teacher-stat-grid">
      <article class="teacher-stat-card stat-total">
        <p class="stat-label">Total Applicants</p>
        <strong class="stat-value">{{ totalApplicantsCount }}</strong>
        <span class="stat-desc">Students who applied to this project</span>
      </article>

      <article class="teacher-stat-card stat-pending">
        <p class="stat-label">Pending</p>
        <strong class="stat-value">{{ pendingCount }}</strong>
        <span class="stat-desc">Applications waiting for review</span>
      </article>

      <article class="teacher-stat-card stat-accepted">
        <p class="stat-label">Accepted / Offer Sent</p>
        <strong class="stat-value stat-value-split">
          <span>{{ acceptedCount }}</span>
          <span class="stat-divider">/</span>
          <span>{{ offerSentCount }}</span>
        </strong>
        <span class="stat-desc">Accepted students / offers waiting for response</span>
      </article>

      <article class="teacher-stat-card stat-collection">
        <p class="stat-label">Supplementary Round</p>
        <strong class="stat-value collection-status">{{ supplementaryStatusTitle }}</strong>
        <span class="stat-desc">{{ supplementaryStatusDescription }}</span>

        <el-button
          v-if="showSupplementaryAction"
          class="collection-action"
          type="danger"
          :disabled="!canRequestSecondRound"
          @click="requestSecondRound"
        >
          {{ supplementaryActionLabel }}
        </el-button>
      </article>
    </section>

    <section class="card-panel table-card">
      <div class="table-toolbar">
        <div class="table-toolbar-main">
          <div class="table-toolbar-left">
            <el-checkbox v-model="checkAllVisible" @change="toggleSelectAll">
              Select All
            </el-checkbox>

            <div class="table-toolbar-actions">
              <el-button v-if="showInterviewAction" plain :disabled="!selectedRows.length" @click="openInterviewPage">
                Interview
              </el-button>
              <el-button type="success" plain :disabled="!selectedRows.length" @click="batchOffer">
                Offer
              </el-button>
              <el-button type="danger" plain :disabled="!selectedRows.length" @click="batchReject">
                Reject
              </el-button>
            </div>
          </div>

          <div class="filter-row">
            <el-select
              v-model="applicantFilters.department"
              clearable
              filterable
              placeholder="Department"
              class="filter-select"
            >
              <el-option
                v-for="item in departmentOptions"
                :key="item"
                :label="item"
                :value="item"
              />
            </el-select>

            <el-select
              v-model="applicantFilters.major"
              clearable
              filterable
              placeholder="Major"
              class="filter-select"
            >
              <el-option
                v-for="item in majorOptions"
                :key="item"
                :label="item"
                :value="item"
              />
            </el-select>

            <el-select
              v-model="applicantFilters.grade"
              clearable
              filterable
              placeholder="Grade"
              class="filter-select"
            >
              <el-option
                v-for="item in gradeOptions"
                :key="item"
                :label="item"
                :value="item"
              />
            </el-select>
          </div>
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
                    {{ (application.student?.name || 'A').slice(0, 1) }}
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
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { applicationPhaseText, deriveApplicationPhase } from '@/composables/studentFlowShared'

const route = useRoute()
const router = useRouter()
const dashboard = ref({})
const selectedIds = ref([])
const checkAllVisible = ref(false)

const applicantFilters = reactive({
  department: '',
  major: '',
  grade: ''
})

const withdrawnDisplayText = {
  STUDENT_WITHDRAWN: 'Withdrawn by student',
  WITHDRAWN_BY_SECOND_ROUND_OPEN: 'Closed for supplementary round',
  WITHDRAWN_AFTER_APPROVED_EXIT: 'Exited project'
}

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

const departmentOptions = computed(() => {
  return uniqueStudentValues('department')
})

const majorOptions = computed(() => {
  return uniqueStudentValues('major')
})

const gradeOptions = computed(() => {
  return uniqueStudentValues('grade')
})

const projectApplications = computed(() => {
  return allApplications.value.filter((application) => {
    return !activeProjectCode.value || application.projectCode === activeProjectCode.value
  })
})

const filteredApplications = computed(() => {
  return applyApplicantFilters(rawApplications.value)
})

const selectedRows = computed(() =>
  filteredApplications.value.filter((item) => selectedIds.value.includes(item.applicationId))
)

const showInterviewAction = computed(() => !secondRoundEnabled.value)

const totalApplicantsCount = computed(() => {
  const applicantIds = new Set()
  projectApplications.value.forEach((application) => {
    applicantIds.add(application.student?.studentId || `application-${application.applicationId}`)
  })
  return applicantIds.size
})

const pendingCount = computed(() =>
  projectApplications.value.filter((item) =>
    ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(
      deriveApplicationPhase(item)
    )
  ).length
)

const activeProjectCapacity = computed(() => Number(activeProject.value?.capacity || 0))
const activeProjectCurrentMembers = computed(() => Number(activeProject.value?.currentMembers || 0))
const acceptedCount = computed(() => activeProjectCurrentMembers.value)
const offerSentCount = computed(() => {
  const activeOfferCount = Number(activeProject.value?.activeOfferCount || 0)
  return Math.max(0, activeOfferCount - acceptedCount.value)
})
const activeProjectHasVacancy = computed(() => activeProjectCapacity.value > activeProjectCurrentMembers.value)
const secondRoundEnabled = computed(() => !!dashboard.value.policy?.secondRoundEnabled)

const canRequestSecondRound = computed(() => {
  return !!activeProject.value
    && activeProjectHasVacancy.value
    && !activeProject.value.secondRoundRequested
    && secondRoundEnabled.value
})

const showSupplementaryAction = computed(() => {
  return canRequestSecondRound.value
})

const supplementaryActionLabel = computed(() => {
  if (!activeProjectHasVacancy.value) return 'Full'
  if (!secondRoundEnabled.value) return 'Locked'
  return 'Open Round'
})

const supplementaryStatusTitle = computed(() => {
  if (!activeProject.value) return '-'
  if (!activeProjectHasVacancy.value) return 'Full'
  if (activeProject.value.secondRoundRequested && secondRoundEnabled.value) return 'Open'
  if (activeProject.value.secondRoundRequested) return 'Requested'
  if (!secondRoundEnabled.value) return 'Locked'
  return 'Ready'
})

const supplementaryStatusDescription = computed(() => {
  if (!activeProject.value) return 'Select one project first.'
  if (!activeProjectHasVacancy.value) return 'This project has no remaining capacity.'
  if (activeProject.value.secondRoundRequested && secondRoundEnabled.value) {
    return 'This project is open for supplementary applications.'
  }
  if (activeProject.value.secondRoundRequested) {
    return 'This project will open once the admin initializes the supplementary round.'
  }
  if (!secondRoundEnabled.value) {
    return 'The admin must initialize the supplementary round before teachers can open underfilled projects.'
  }
  return 'The global round is open. Open this underfilled project to accept supplementary applications.'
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

function applyApplicantFilters(list) {
  return (list || []).filter((application) => {
    if (activeProjectCode.value && application.projectCode !== activeProjectCode.value) {
      return false
    }
    if (applicantFilters.department && application.student?.department !== applicantFilters.department) {
      return false
    }
    if (applicantFilters.major && application.student?.major !== applicantFilters.major) {
      return false
    }
    if (applicantFilters.grade && application.student?.grade !== applicantFilters.grade) {
      return false
    }
    return true
  })
}

function uniqueStudentValues(field) {
  return [...new Set(
    allApplications.value
      .map((item) => item.student?.[field])
      .filter(Boolean)
  )]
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
  return (values || []).filter(Boolean).join(' / ')
}

function maskName(application) {
  return application.student?.name || 'Anonymous Candidate'
}

function academicLine(student = {}) {
  return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || 'Academic profile missing'
}

function statusType(application) {
  const phase = deriveApplicationPhase(application)
  if (phase === 'ACCEPTED') return 'success'
  if (phase === 'OFFER_SENT') return 'warning'
  if (['REJECTED', 'WITHDRAWN'].includes(phase)) return 'danger'
  return 'info'
}

function displayStatus(application) {
  if (application && typeof application === 'object') {
    const displayType = application.withdrawnDisplayType || application.displayType || application.statusDisplayType
    if (displayType && withdrawnDisplayText[displayType]) {
      return withdrawnDisplayText[displayType]
    }
    return applicationPhaseText(deriveApplicationPhase(application))
  }

  const map = {
    PENDING: 'Pending',
    PROVISIONAL_ACCEPTED: 'Provisional Offer',
    ACCEPTED: 'Accepted',
    REJECTED: 'Rejected',
    WITHDRAWN: 'Withdrawn'
  }
  return map[application] || applicationPhaseText(application)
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
  if (!showInterviewAction.value) {
    ElMessage.warning('The supplementary round does not use interviews. Please choose Offer or Reject.')
    return
  }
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
  if (!activeProject.value) return
  router.push({
    name: 'teacher-project-detail',
    params: { projectCode: activeProject.value.projectCode }
  })
}

async function requestSecondRound() {
  if (!activeProject.value || !canRequestSecondRound.value) {
    ElMessage.warning(supplementaryStatusDescription.value)
    return
  }

  try {
    const response = await api.post(`/flow/teacher/projects/${activeProject.value.projectCode}/second-round-request`)
    ElMessage.success(response.data?.message || 'Supplementary Round opened for this project.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to open the supplementary round for this project.')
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
        return api.post('/flow/teacher/offers', payload).then(assertBusinessSuccess)
      })
    )
    ElMessage.success(successMessageTemplate.replace('{count}', String(selectedRows.value.length)))
    selectedIds.value = []
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || 'Batch action failed.')
  }
}

function assertBusinessSuccess(response) {
  const body = response?.data
  if (body?.code && body.code !== 200) {
    throw new Error(body.message || 'Batch action failed.')
  }
  return response
}

function canIssueOffer(application) {
  const phase = deriveApplicationPhase(application)
  if (application?.secondRoundApplication) {
    return application.status === 'PENDING' && phase === 'SUBMITTED'
  }
  return application?.status === 'PENDING' && phase === 'INTERVIEW_CONFIRMED'
}

async function batchOffer() {
  const invalidRows = selectedRows.value.filter((application) => !canIssueOffer(application))
  if (invalidRows.length) {
    ElMessage.warning('Normal-round offers require a confirmed interview slot. Use Interview first, or select only interview-confirmed candidates.')
    return
  }
  await executeGroupedProjectAction('offerApplicationIds', 'Issued offers to {count} candidate(s).')
}

async function batchReject() {
  await executeGroupedProjectAction('rejectApplicationIds', 'Rejected {count} candidate(s).')
}

onMounted(fetchDashboard)
</script>

<style scoped>
.page-wrap {
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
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
}

.card-panel,
.warning-card {
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
  box-shadow: var(--shadow-soft);
  padding: 22px;
}

.capsule-rail {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 8px;
  border-radius: 14px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
  overflow-x: auto;
  scrollbar-width: none;
}

.capsule-rail::-webkit-scrollbar {
  display: none;
}

.project-chip {
  border: 1px solid transparent;
  background: transparent;
  color: #6b7280;
  border-radius: 10px;
  padding: 8px 16px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.2s ease, color 0.2s ease, box-shadow 0.2s ease, transform 0.12s ease;
  white-space: nowrap;
}

.project-chip:hover:not(.publish-project-chip) {
  background: #fff2f2;
  color: #b4232a;
}

.project-chip.active:not(.publish-project-chip) {
  background: #e5484d;
  color: #ffffff;
  box-shadow: 0 6px 16px rgba(229, 72, 77, 0.25);
}

.publish-project-chip {
  background: #1f2937;
  color: #ffffff;
  border: 1px solid #1f2937;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(31, 41, 55, 0.18);
}

.publish-project-chip:hover {
  background: #111827;
  border-color: #111827;
  color: #ffffff;
  box-shadow: 0 10px 24px rgba(17, 24, 39, 0.28);
  transform: translateY(-2px);
}

.project-context-inline {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 22px;
  margin-top: 6px;
}

.project-info h3,
h3,
p {
  margin: 0;
}

.project-info h3 {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-strong);
}

.project-info span {
  font-size: 13px;
  color: var(--text-muted);
}

.view-project-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 15px;
  font-weight: 600;
  padding: 9px 18px;
  border-radius: 999px;
  background: #f3ede4;
  color: var(--primary);
  border: 1px solid rgba(122, 104, 86, 0.15);
  cursor: pointer;
  transition: all 0.2s ease;
}

.view-project-link:hover {
  background: #7a6856;
  color: #ffffff;
  box-shadow: 0 6px 14px rgba(122, 104, 86, 0.25);
  transform: translateY(-1px);
}

.warning-card {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  background: linear-gradient(180deg, #fffaf2 0%, #fff 100%);
}

.teacher-stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
  margin-bottom: 6px;
}

.teacher-stat-card {
  min-height: 210px;
  border-radius: 24px;
  padding: 26px 24px;
  border: 1px solid rgba(226, 218, 207, 0.8);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-shadow: 0 14px 28px rgba(64, 46, 31, 0.06);
}

.stat-pending {
  background: #fff1eb;
}

.stat-accepted {
  background: #eef4ff;
}

.stat-total {
  background: #f4edff;
}

.stat-collection {
  position: relative;
  background: #222a68;
  color: #ffffff;
}

.stat-label {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #202858;
}

.stat-collection .stat-label {
  color: #ffffff;
}

.stat-value {
  display: block;
  margin-top: 22px;
  font-size: 54px;
  line-height: 1;
  font-weight: 800;
  color: #202858;
}

.stat-value-split {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.stat-divider {
  font-size: 34px;
  font-weight: 700;
  color: rgba(32, 40, 88, 0.46);
}

.collection-status {
  font-size: 36px;
}

.stat-collection .stat-value {
  color: #ffffff;
}

.stat-desc {
  display: block;
  margin-top: 18px;
  font-size: 14px;
  line-height: 1.5;
  color: #6f748c;
}

.stat-collection .stat-desc {
  color: rgba(255, 255, 255, 0.82);
}

.collection-action {
  position: absolute;
  top: 20px;
  right: 18px;
  width: auto;
  min-width: 0;
  height: 32px;
  margin-top: 0;
  padding: 0 14px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.table-toolbar {
  display: grid;
  gap: 14px;
  padding: 14px 0 18px;
  border-bottom: 1px solid var(--border);
  margin-bottom: 6px;
}

.filter-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.filter-select {
  width: 190px;
}

.table-toolbar-main {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.table-toolbar-left,
.table-toolbar-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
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
  margin: 0;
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
  .teacher-stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .project-context-inline,
  .warning-card {
    flex-direction: column;
    align-items: stretch;
  }
}

@media (max-width: 720px) {
  .teacher-stat-grid {
    grid-template-columns: 1fr;
  }

  .table-toolbar-main,
  .table-toolbar-left,
  .table-toolbar-actions,
  .filter-row {
    flex-direction: column;
    align-items: stretch;
  }

  .app-table th,
  .app-table td {
    white-space: nowrap;
  }
}
</style>
