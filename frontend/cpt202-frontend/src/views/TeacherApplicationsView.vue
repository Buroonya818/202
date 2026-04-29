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
            {{ project.title }}
        </button>

        <button
            type="button"
            class="project-chip publish-project-chip"
            @click="router.push('/teacher/applications/publish')"
        >
            + Publish Project
        </button>
    </section>

    <section
      v-if="activeProject"
      class="project-context-inline"
    >
      <div class="project-info">
        <h3>{{ activeProject.title }}</h3>
        <span>{{ activeProject.projectCode }}</span>
      </div>

      <button
        class="view-project-link"
        @click="openProjectDetail"
      >
        View Project Detail →
      </button>
    </section>

    <section v-if="hasUnknownProjectCode" class="warning-card">
      <p>The requested project could not be located. The filter came from the legacy `/teacher/projects` entry.</p>
      <el-button plain @click="setProjectFilter('')">Show All Applications</el-button>
    </section>

    <section v-if="activeProject" class="teacher-stat-grid">
        <article class="teacher-stat-card stat-pending">
            <p class="stat-label">Pending</p>
            <strong class="stat-value">{{ pendingCount }}</strong>
            <span class="stat-desc">Applications waiting for review</span>
        </article>

        <article class="teacher-stat-card stat-accepted">
            <p class="stat-label">Accepted / Offer Sent</p>
            <strong class="stat-value">{{ acceptedOfferCount }}</strong>
            <span class="stat-desc">Students accepted or offered</span>
        </article>

        <article class="teacher-stat-card stat-closed">
            <p class="stat-label">Closed</p>
            <strong class="stat-value">{{ closedCount }}</strong>
            <span class="stat-desc">Applications already closed</span>
        </article>

        <article class="teacher-stat-card stat-collection">
            <p class="stat-label">Supplementary Recruitment</p>

            <template v-if="!activeProject">
                <strong class="stat-value">
                    {{ supplementaryRecruitmentCount }}
                </strong>

                <span class="stat-desc">
                    Projects currently open for supplementary recruitment
                </span>
            </template>

            <template v-else>
                <strong class="stat-value collection-status">
                    Locked
                </strong>

                <span class="stat-desc">
                    Waiting for admin to open the supplementary recruitment period.
                </span>
            </template>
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
                      <el-button plain :disabled="!selectedRows.length" @click="openInterviewPage">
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
                      allow-create
                      default-first-option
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
                      allow-create
                      default-first-option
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
                      allow-create
                      default-first-option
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
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { applicationPhaseText, deriveApplicationPhase } from '@/composables/studentFlowShared'

const route = useRoute()
const router = useRouter()
const dashboard = ref({})
const selectedIds = ref([])
const checkAllVisible = ref(false)
const delegateDrafts = reactive({})
const teacherConfirmedSupplementary = ref(false)
const openedSupplementaryProjectCodes = ref([])

const applicantFilters = reactive({
    department: '',
    major: '',
    grade: ''
})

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
    return [...new Set(
        allApplications.value
            .map((item) => item.student?.department)
            .filter(Boolean)
    )]
})

const majorOptions = computed(() => {
    return [...new Set(
        allApplications.value
            .map((item) => item.student?.major)
            .filter(Boolean)
    )]
})

const gradeOptions = computed(() => {
    return [...new Set(
        allApplications.value
            .map((item) => item.student?.grade)
            .filter(Boolean)
    )]
})

const filteredApplications = computed(() => {
    let list = rawApplications.value

    if (activeProjectCode.value) {
        list = list.filter((application) => application.projectCode === activeProjectCode.value)
    }

    if (applicantFilters.department) {
        list = list.filter((application) => {
            return application.student?.department === applicantFilters.department
        })
    }

    if (applicantFilters.major) {
        list = list.filter((application) => {
            return application.student?.major === applicantFilters.major
        })
    }

    if (applicantFilters.grade) {
        list = list.filter((application) => {
            return application.student?.grade === applicantFilters.grade
        })
    }

    return list
})

const isAllCapacityFilled = computed(() => {
    const projects = activeProject.value
        ? [activeProject.value]
        : (dashboard.value.projects || [])

    if (!projects.length) {
        return false
    }

    return projects.every((project) => {
        const capacity = Number(project.capacity || 0)
        const currentMembers = Number(project.currentMembers || 0)

        return capacity > 0 && currentMembers >= capacity
    })
})

const selectedRows = computed(() =>
  filteredApplications.value.filter((item) => selectedIds.value.includes(item.applicationId))
)

const pendingCount = computed(() =>
  filteredApplications.value.filter((item) =>
    ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(deriveApplicationPhase(item))
  ).length
)

const acceptedOfferCount = computed(() =>
  filteredApplications.value.filter((item) =>
    ['ACCEPTED', 'OFFER_SENT', 'PROVISIONAL_ACCEPTED'].includes(deriveApplicationPhase(item))
  ).length
)

const closedCount = computed(() =>
  filteredApplications.value.filter((item) =>
    ['REJECTED', 'WITHDRAWN', 'CLOSED'].includes(deriveApplicationPhase(item))
  ).length
)

const supplementaryRecruitmentCount = computed(() =>
  (dashboard.value.projects || []).filter((project) =>
    project.supplementaryRecruitmentOpen ||
    project.collectionOpen ||
    project.secondRoundOpen ||
    project.inSupplementaryRecruitment ||
    openedSupplementaryProjectCodes.value.includes(project.projectCode)
  ).length
)

const activeProjectLabel = computed(() => {
  if (!activeProjectCode.value) return 'All Applications'
  return activeProject.value?.title || activeProjectCode.value
})

const currentProjectCapacity = computed(() => {
  if (!activeProject.value) {
    return 0
  }

  return Number(
    activeProject.value.capacity ||
    activeProject.value.quota ||
    activeProject.value.maxStudents ||
    activeProject.value.maxStudentCount ||
    0
  )
})

const currentProjectAcceptedCount = computed(() => {
  if (!activeProjectCode.value) {
    return 0
  }

  return allApplications.value.filter((item) => {
    return item.projectCode === activeProjectCode.value &&
      ['ACCEPTED', 'OFFER_SENT', 'PROVISIONAL_ACCEPTED'].includes(deriveApplicationPhase(item))
  }).length
})

const isCurrentProjectFull = computed(() => {
  if (!activeProject.value || !currentProjectCapacity.value) {
    return false
  }

  return currentProjectAcceptedCount.value >= currentProjectCapacity.value
})

const isCollectionTimeOpen = computed(() => {
  return Boolean(
    dashboard.value.policy?.secondRoundEnabled ||
    dashboard.value.policy?.supplementaryRecruitmentEnabled ||
    dashboard.value.policy?.collectionEnabled ||
    dashboard.value.collectionOpen ||
    dashboard.value.supplementaryRecruitmentOpen
  )
})

const canConfirmSupplementary = computed(() => {
  return Boolean(
    activeProject.value &&
    isCollectionTimeOpen.value &&
    !isCurrentProjectFull.value &&
    !isCurrentProjectSupplementaryOpen.value
  )
})

const canOpenCollection = computed(() => {
  return Boolean(
    canConfirmSupplementary.value &&
    teacherConfirmedSupplementary.value
  )
})

const collectionHint = computed(() => {
  if (!activeProject.value) {
    return 'Select one project first.'
  }

  if (isCurrentProjectSupplementaryOpen.value) {
    return 'Supplementary recruitment is already open for this project.'
  }

  if (!isCollectionTimeOpen.value) {
    return 'Waiting for admin to open supplementary recruitment period.'
  }

  if (isCurrentProjectFull.value) {
    return 'This project is already full.'
  }

  if (!teacherConfirmedSupplementary.value) {
    return 'This project has vacancies. Please confirm supplementary recruitment first.'
  }

  return 'Ready to open supplementary recruitment for this project.'
})

const isCurrentProjectSupplementaryOpen = computed(() => {
  if (!activeProject.value) {
    return false
  }

  return Boolean(
    activeProject.value.supplementaryRecruitmentOpen ||
    activeProject.value.collectionOpen ||
    activeProject.value.secondRoundOpen ||
    activeProject.value.inSupplementaryRecruitment ||
    openedSupplementaryProjectCodes.value.includes(activeProject.value.projectCode)
  )
})

function confirmSupplementaryRecruitment() {
  if (!canConfirmSupplementary.value) {
    ElMessage.warning(collectionHint.value)
    return
  }

  teacherConfirmedSupplementary.value = true
  ElMessage.success('Supplementary recruitment confirmed.')
}

function openSupplementaryRecruitment() {
  if (!canOpenCollection.value) {
    ElMessage.warning(collectionHint.value)
    return
  }

  const project = activeProject.value

  if (!project) {
    return
  }

  if (!openedSupplementaryProjectCodes.value.includes(project.projectCode)) {
    openedSupplementaryProjectCodes.value = [
      ...openedSupplementaryProjectCodes.value,
      project.projectCode
    ]
  }

  project.supplementaryRecruitmentOpen = true
  teacherConfirmedSupplementary.value = false
  ElMessage.success('Supplementary recruitment opened for this project.')
}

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
  teacherConfirmedSupplementary.value = false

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
    if (!isAllCapacityFilled.value) {
        ElMessage.warning('The admitted list can only be exported after all places are filled.')
        return
    }

    const admitted = allApplications.value.filter((item) => {
        const phase = deriveApplicationPhase(item)

        const matchProject = activeProjectCode.value
            ? item.projectCode === activeProjectCode.value
            : true

        return matchProject && ['ACCEPTED', 'OFFER_SENT', 'PROVISIONAL_ACCEPTED'].includes(phase)
    })

    if (!admitted.length) {
        ElMessage.warning('There are no admitted students to export.')
        return
    }

    const rows = admitted.map((item) => ({
        Name: item.student?.name || '',
        StudentId: item.student?.studentId || item.student?.id || '',
        Department: item.student?.department || '',
        Major: item.student?.major || '',
        Grade: item.student?.grade || '',
        Project: item.projectTitle || item.projectCode || '',
        Status: displayStatus(item)
    }))

    const headers = ['Name', 'StudentId', 'Department', 'Major', 'Grade', 'Project', 'Status']

    const csvContent = [
        headers.join(','),
        ...rows.map((row) =>
            headers.map((header) => {
                const value = String(row[header] ?? '')
                return `"${value.replace(/"/g, '""')}"`
            }).join(',')
        )
    ].join('\n')

    const blob = new Blob(['\uFEFF' + csvContent], {
        type: 'text/csv;charset=utf-8;'
    })

    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = activeProjectCode.value
        ? `admitted-students-${activeProjectCode.value}.csv`
        : 'admitted-students-all-projects.csv'

    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)

    ElMessage.success('Admitted students exported as CSV.')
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

/* ===============================
   Capsule Rail – Modern Warm
================================= */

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

/* ===============================
   Base Project Chip
================================= */

.project-chip {
  border: 1px solid transparent;
  background: transparent;
  color: #6b7280;

  border-radius: 10px;
  padding: 8px 16px;
  font-size: 14px;
  font-weight: 500;

  cursor: pointer;
  transition:
    background 0.2s ease,
    color 0.2s ease,
    box-shadow 0.2s ease,
    transform 0.12s ease;

  white-space: nowrap;
}

/* Hover – 轻暖红 */
.project-chip:hover:not(.publish-project-chip) {
  background: #fff2f2;
  color: #b4232a;
}

/* ===============================
   Active – 仅普通项目
================================= */

.project-chip.active:not(.publish-project-chip) {
  background: #e5484d;
  color: #ffffff;
  box-shadow: 0 6px 16px rgba(229, 72, 77, 0.25);
}

/* ===============================
   Publish Button – 独立逻辑
================================= */

.publish-project-chip {
  background: #1f2937;
  color: #ffffff;
  border: 1px solid #1f2937;

  font-weight: 600;
  border-radius: 10px;

  box-shadow: 0 4px 12px rgba(31, 41, 55, 0.18);
}

/* Hover – 微浮起 */
.publish-project-chip:hover {
  background: #111827;
  border-color: #111827;
  color: #ffffff;

  box-shadow: 0 10px 24px rgba(17, 24, 39, 0.28);
  transform: translateY(-2px);
}

/* Click – 按压反馈 */
.publish-project-chip:active {
  transform: translateY(0px) scale(0.97);
  box-shadow: 0 3px 8px rgba(17, 24, 39, 0.2);
}

/* Active 状态保持稳定 */
.publish-project-chip.active {
  background: #111827;
  border-color: #111827;
  color: #ffffff;
  transform: none;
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

.project-context-inline {
  display: flex;
  justify-content: space-between;
  align-items: center;

  padding: 0 22px 0px 22px; 
  margin-top: 6px;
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

  font-size: 18px !important;  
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

.project-info h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--text-strong);
}

.project-info span {
  font-size: 13px;
  color: var(--text-muted);
}

.view-project-link {
  font-size: 14px;
  font-weight: 600;
  color: var(--primary);
  background: transparent;
  border: none;
  cursor: pointer;
  padding: 6px 10px;
  border-radius: 8px;
  transition: background 0.2s ease, color 0.2s ease;
}

.view-project-link:hover {
  background: var(--primary-soft);
}

.teacher-stat-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 20px;
    margin-bottom: 24px;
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

.stat-closed {
    background: #f4edff;
}

.stat-collection {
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

.collection-status {
    font-size: 38px;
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
    width: 100%;
    height: 44px;
    margin-top: 18px;
    border: none;
    border-radius: 14px;
    background: #ff5f66;
    font-weight: 700;
}

.collection-action:hover {
    background: #f04e56;
}

.collection-action.is-disabled,
.collection-action.is-disabled:hover {
    background: rgba(255, 255, 255, 0.28);
    color: rgba(255, 255, 255, 0.72);
}

@media (max-width: 1180px) {
    .teacher-stat-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 720px) {
    .teacher-stat-grid {
        grid-template-columns: 1fr;
    }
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
