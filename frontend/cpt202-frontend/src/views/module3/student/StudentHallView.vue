<template>
  <section :class="{ 'clearing-mode': isSecondRoundMode() }">
    <el-alert
      v-if="isSecondRoundMode()"
      title="Supplementary Round is open"
      type="warning"
      description="You may submit one supplementary application. Choose carefully because this round is limited."
      show-icon
      :closable="false"
      class="phase-banner"
    />
    <el-alert
      v-if="hasAcceptedOffer()"
      title="You have accepted an offer"
      type="info"
      description="New applications are locked. You can still browse projects and view details."
      show-icon
      :closable="false"
      class="phase-banner accepted-banner"
    />

    <section class="page-title">
      <h2>Browse Projects</h2>
      <p>Search available projects, review supervisor details, save favorites, and submit applications.</p>
    </section>

    <section class="filter-panel">
      <div class="filter-row">
        <div class="filter-box large-filter">
          <label>Keyword</label>
          <input v-model="filters.keyword" type="text" placeholder="Search project title, AI, web, or skills">
        </div>

        <div class="filter-box">
          <label>Department</label>
          <select v-model="filters.department">
            <option value="">All departments</option>
            <option v-for="department in displayList(dashboard.departments)" :key="department" :value="department">{{ department }}</option>
          </select>
        </div>

        <div class="filter-box">
          <label>Tag</label>
          <select v-model="filters.tag">
            <option value="">All tags</option>
            <option v-for="tag in displayList(dashboard.tags)" :key="tag" :value="tag">{{ tag }}</option>
          </select>
        </div>

        <div class="filter-box">
          <label>Status</label>
          <select v-model="filters.status">
            <option value="all">All</option>
            <option value="applied">Applied</option>
            <option value="open">Open</option>
          </select>
        </div>
      </div>

      <div class="filter-actions">
        <button class="secondary-btn" @click="resetFilters">Reset</button>
        <button class="primary-btn" @click="fetchDashboard(apiFilters)">Search</button>
      </div>
    </section>

    <section class="results-header">
      <div>
        <h3>Project Results</h3>
        <p>Showing {{ sortedProjects.length }} / {{ (dashboard.projects || []).length }} projects</p>
      </div>
      <p class="usage-copy">{{ applicationUsageText }}</p>
    </section>

    <section class="project-grid">
      <div v-for="(project, index) in sortedProjects" :key="project.projectCode" class="project-card" :class="{ featured: index === 0 }">
        <div class="card-top">
          <div>
            <span v-if="index === 0" class="badge">Featured</span>
            <span v-if="isSecondRoundMode() && project.secondRoundProject" class="badge clearing-badge">Supplementary</span>
            <h4>{{ text(project.title) }}</h4>
            <p>{{ teacherLine(project.teacher) }}</p>
          </div>
          <button class="heart-btn" :class="{ active: project.favorited }" :title="project.favorited ? 'Remove favorite' : 'Add favorite'" @click="toggleFavorite(project)">
            {{ project.favorited ? 'Saved' : 'Save' }}
          </button>
        </div>

        <p class="project-desc">{{ text(project.description) }}</p>

        <div class="tag-row">
          <span v-for="tag in projectTags(project)" :key="tag">{{ tag }}</span>
        </div>

        <div class="meta-grid">
          <div class="meta-item">
            <span class="meta-label">Capacity</span>
            <strong>{{ project.capacity ?? '-' }} students</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">Supervisor</span>
            <strong>{{ text(project.teacher?.name) || 'TBD' }}</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">Published</span>
            <strong>{{ formatDate(project.createdAt) }}</strong>
          </div>
        </div>

        <div class="card-actions hall-actions">
          <button class="secondary-btn" @click="toggleFavorite(project)">
            {{ project.favorited ? 'Unfavorite' : 'Favorite' }}
          </button>
          <button class="secondary-btn" @click="openDetail(project.projectCode)">Details</button>
          <button
            class="primary-btn"
            :disabled="isProjectActionDisabled(project)"
            @click="openApplyDialog(project)"
          >
            {{ projectActionLabel(project) }}
          </button>
        </div>
      </div>
    </section>

    <el-dialog v-model="applyDialogVisible" width="560px" title="Submit Application">
      <el-alert
        v-if="isSecondRoundMode()"
        title="Supplementary application"
        type="warning"
        description="You can submit only one project in this round. Accepted supplementary applications move directly to final admission."
        :closable="false"
        show-icon
        class="dialog-banner"
      />

      <div v-if="selectedProject" class="dialog-copy">
        <h3>{{ text(selectedProject.title) }}</h3>
        <p class="muted">{{ teacherLine(selectedProject.teacher) }}</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="Resume">
          <el-select v-model="applicationForm.selectedResumeUrl" placeholder="Select a resume">
            <el-option v-for="resume in resumeOptions()" :key="resume.value" :label="resume.label" :value="resume.value" />
          </el-select>
        </el-form-item>

        <el-form-item label="Motivation">
          <el-input v-model="applicationForm.motivation" type="textarea" :rows="5" />
        </el-form-item>

        <div v-if="applicationForm.questionAnswers.length" class="additional-questions">
          <div v-for="item in applicationForm.questionAnswers" :key="item.questionId" class="question-answer">
            <label>
              {{ item.questionText }}
              <span v-if="item.required" class="required-mark">*</span>
            </label>
            <el-input v-model="item.answerText" type="textarea" :rows="3" maxlength="1000" show-word-limit />
          </div>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="applyDialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApplication">Submit</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useStudentProjects } from '@/composables/useStudentProjects'

const router = useRouter()
const {
  projectsData: dashboard,
  fetchProjects: fetchDashboard,
  text,
  displayList,
  teacherLine,
  formatDate,
  applicationPhase,
  isProfileReady,
  isSecondRoundMode,
  hasAcceptedOffer,
  applicationSlotLimit,
  remainingSlots,
  canSubmitNewApplication
} = useStudentProjects()

const applyDialogVisible = ref(false)
const selectedProject = ref(null)
const submitting = ref(false)
const filters = reactive({ keyword: '', department: '', tag: '', status: 'all' })
const applicationForm = reactive({
  selectedResumeUrl: '',
  selectedResumeLabel: '',
  motivation: '',
  groupLeaderRequest: false,
  questionAnswers: []
})

const apiFilters = computed(() => ({
  keyword: filters.keyword || undefined,
  department: filters.department || undefined,
  tag: filters.tag || undefined
}))

const filteredProjects = computed(() => (dashboard.value.projects || []).filter((project) => {
  if (filters.status === 'applied' && !hasProjectApplication(project)) return false
  if (filters.status === 'open' && hasProjectApplication(project)) return false
  return true
}))

const sortedProjects = computed(() => [...filteredProjects.value])

const applicationUsageText = computed(() => {
  const activeCount = Number(dashboard.value.summary?.activeApplicationCount || 0)
  if (hasAcceptedOffer()) return 'Applications are locked after accepting an offer.'
  if (isSecondRoundMode()) {
    return `Supplementary Round: ${activeCount} / ${applicationSlotLimit()} used, ${remainingSlots()} remaining.`
  }
  return `Normal Round: ${activeCount} / ${applicationSlotLimit()} application slots used.`
})

function resumeFileName(url) {
  if (!url) return 'Resume'
  const clean = String(url).split(/[?#]/)[0]
  return clean.split('/').pop() || clean
}

function resumeOptions() {
  const metadata = dashboard.value.student?.resumeMetadata || []
  if (Array.isArray(metadata) && metadata.length) {
    return metadata
      .map((item) => ({
        label: item.label || item.fileName || item.name || resumeFileName(item.url || item.resumeUrl),
        value: item.url || item.resumeUrl
      }))
      .filter((item) => item.value)
  }
  return []
}

function projectTags(project) {
  const tags = displayList(project.tags).slice(0, 4)
  return tags.length ? tags : displayList(project.requiredSkills).slice(0, 4)
}

function applicationQuestions(project) {
  return Array.isArray(project?.applicationQuestions) ? project.applicationQuestions : []
}

function buildQuestionAnswers(project) {
  return applicationQuestions(project).map((question) => ({
    questionId: question.questionId,
    questionText: question.questionText,
    required: question.required !== false,
    answerText: ''
  }))
}

function hasProjectApplication(project) {
  return !!project?.application && applicationPhase(project.application) !== 'WITHDRAWN'
}

function isProjectApplying(project) {
  return ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(applicationPhase(project?.application))
}

function isProjectLocked(project) {
  return ['REJECTED', 'OFFER_SENT', 'ACCEPTED'].includes(applicationPhase(project?.application))
}

function projectActionLabel(project) {
  const phase = applicationPhase(project?.application)
  if (phase === 'SUBMITTED') return 'View Application'
  if (phase === 'INTERVIEW_INVITED') return 'Interview Invited'
  if (phase === 'INTERVIEW_CONFIRMED') return 'Interview Confirmed'
  if (phase === 'INTERVIEW_DECLINED') return 'Interview Declined'
  if (phase === 'REJECTED') return 'Rejected'
  if (phase === 'OFFER_SENT') return 'Offer Pending'
  if (phase === 'ACCEPTED') return 'Accepted'
  if (!project?.application && hasAcceptedOffer()) return 'Locked'
  const status = project?.application?.status
  if (status === 'PENDING') return 'View Application'
  if (status === 'REJECTED') return 'Rejected'
  if (status === 'PROVISIONAL_ACCEPTED') return 'Offer Pending'
  if (status === 'ACCEPTED') return 'Accepted'
  return 'Apply'
}

function isProjectActionDisabled(project) {
  if (isProjectLocked(project)) return true
  return !isProjectApplying(project) && !canSubmitNewApplication()
}

function resetFilters() {
  filters.keyword = ''
  filters.department = ''
  filters.tag = ''
  filters.status = 'all'
  fetchDashboard()
}

function openDetail(projectCode) {
  router.push({ name: 'student-project-detail', params: { projectCode } })
}

function warnCannotApply() {
  if (hasAcceptedOffer()) {
    ElMessage.warning('You have accepted an offer and cannot submit new applications.')
    router.push('/student/tracker')
    return
  }

  if (isSecondRoundMode()) {
    ElMessage.warning('Your supplementary application slot is already used. Check existing records in My Applications.')
    router.push('/student/tracker')
    return
  }

  ElMessage.warning('All normal application slots are used. Withdraw a pending application before submitting another one.')
  router.push('/student/tracker')
}

function openApplyDialog(project) {
  if (!isProfileReady()) {
    ElMessage.warning('Please complete your profile before applying.')
    router.push('/student/profile')
    return
  }

  if (isProjectApplying(project)) {
    router.push('/student/tracker')
    return
  }

  if (isProjectLocked(project)) return

  if (!canSubmitNewApplication()) {
    warnCannotApply()
    return
  }

  selectedProject.value = project
  const firstResume = resumeOptions()[0]
  applicationForm.selectedResumeUrl = firstResume?.value || ''
  applicationForm.selectedResumeLabel = firstResume?.label || ''
  applicationForm.motivation = ''
  applicationForm.groupLeaderRequest = false
  applicationForm.questionAnswers = buildQuestionAnswers(project)
  applyDialogVisible.value = true
}

async function submitApplication() {
  if (!selectedProject.value) return

  submitting.value = true
  try {
    const selectedResume = resumeOptions().find((item) => item.value === applicationForm.selectedResumeUrl)
    const response = await api.post('/browse-projects/student/applications', {
      projectCode: selectedProject.value.projectCode,
      selectedResumeUrl: applicationForm.selectedResumeUrl,
      selectedResumeLabel: selectedResume?.label || resumeFileName(applicationForm.selectedResumeUrl),
      motivation: applicationForm.motivation,
      groupLeaderRequest: applicationForm.groupLeaderRequest,
      questionAnswers: applicationForm.questionAnswers.map((item) => ({
        questionId: item.questionId,
        answerText: item.answerText
      }))
    })
    ElMessage.success(response.data?.message || 'Application submitted.')
    applyDialogVisible.value = false
    await fetchDashboard(apiFilters.value)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Application submission failed.')
  } finally {
    submitting.value = false
  }
}

async function toggleFavorite(project) {
  try {
    if (project.favorited) {
      const response = await api.delete(`/browse-projects/student/favorites/${project.projectCode}`)
      ElMessage.success(response.data?.message || 'Removed from favorites.')
    } else {
      const response = await api.post(`/browse-projects/student/favorites/${project.projectCode}`)
      ElMessage.success(response.data?.message || 'Added to favorites.')
    }
    await fetchDashboard(apiFilters.value)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to update favorite status.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../../../website_template/student_web/browse-projects.css"></style>
<style scoped>
.dialog-copy {
  margin-bottom: 16px;
}

.dialog-banner {
  margin-bottom: 16px;
}

.additional-questions {
  display: grid;
  gap: 14px;
}

.question-answer {
  display: grid;
  gap: 8px;
}

.question-answer label {
  font-weight: 700;
  color: #3f4050;
}

.required-mark {
  color: #d23f31;
}

.muted {
  color: #8a8da5;
}

.usage-copy {
  color: #7d8198;
  margin: 0;
}

.hall-actions {
  display: flex;
  gap: 8px;
}

.hall-actions > button {
  flex: 1;
}

.heart-btn {
  border: 1px solid #e5e7eb;
  background: #fff;
  border-radius: 999px;
  padding: 6px 10px;
  cursor: pointer;
  color: #6b7280;
  font-size: 12px;
  font-weight: 800;
}

.heart-btn.active {
  border-color: #ffd1d1;
  background: #fff5f5;
  color: #d23f31;
}

.phase-banner {
  margin-bottom: 24px;
  border-radius: 16px;
}

.accepted-banner {
  border-color: #bfd7ff;
  background: #f4f8ff;
}

.clearing-badge {
  background: #fff8e1;
  color: #f57c00;
  border: 1px solid #ffe082;
}

.clearing-mode .primary-btn {
  background: #f57c00;
}

.clearing-mode .secondary-btn {
  background: #fff8e1;
  color: #f57c00;
}

.clearing-mode .badge:not(.clearing-badge) {
  background: #f57c00;
}
</style>
