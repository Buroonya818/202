<template>
  <section :class="{ 'clearing-mode': isSecondRoundMode() }">
    <el-alert
      v-if="isSecondRoundMode()"
      title="Supplementary Round is open"
      type="warning"
      description="Favorites follow the same application rules as Browse Projects. Supplementary badges appear only after the round opens."
      show-icon
      :closable="false"
      class="phase-banner"
    />
    <el-alert
      v-if="hasAcceptedOffer()"
      title="You have accepted an offer"
      type="info"
      description="New applications are locked. Favorites remain available for browsing, details, and cleanup."
      show-icon
      :closable="false"
      class="phase-banner accepted-banner"
    />

    <section class="page-title">
      <h2>Favorites</h2>
      <p>Review saved projects, compare details, and continue applications from one place.</p>
    </section>

    <section class="results-header">
      <div>
        <h3>Saved Projects</h3>
        <p>{{ favoriteProjects.length }} project(s) saved</p>
      </div>
      <p class="usage-copy">{{ applicationUsageText }}</p>
    </section>

    <section v-if="favoriteProjects.length" class="project-grid">
      <div
        v-for="(project, index) in favoriteProjects"
        :key="project.projectCode"
        class="project-card"
        :class="{ featured: index === 0 }"
      >
        <div class="card-top">
          <div>
            <span v-if="index === 0" class="badge">Top Saved</span>
            <span v-if="isSecondRoundMode() && project.secondRoundProject" class="badge clearing-badge">Supplementary</span>
            <h4>{{ text(project.title) }}</h4>
            <p>{{ teacherLine(project.teacher) }}</p>
          </div>
          <button class="heart-btn active" title="Remove favorite" @click="toggleFavorite(project)">
            Saved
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
          <button class="secondary-btn" @click="toggleFavorite(project)">Unfavorite</button>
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

    <section v-else class="empty-state">
      <h3>No saved projects yet</h3>
      <p>Save projects from Browse Projects, then return here to compare and apply.</p>
      <button class="secondary-btn" @click="router.push('/student/hall')">Browse Projects</button>
    </section>

    <el-dialog v-model="applyDialogVisible" width="560px" title="Submit Application">
      <el-alert
        v-if="isSecondRoundMode()"
        title="Supplementary application"
        type="warning"
        description="You can submit only one project in this round. Confirm this is the project you want to keep."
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
} = useStudentProjects('/browse-projects/student/favorites')

const applyDialogVisible = ref(false)
const selectedProject = ref(null)
const submitting = ref(false)
const applicationForm = reactive({
  selectedResumeUrl: '',
  selectedResumeLabel: '',
  motivation: '',
  groupLeaderRequest: false,
  questionAnswers: []
})

const favoriteProjects = computed(() => (dashboard.value.projects || []).filter((item) => item.favorited))

const applicationUsageText = computed(() => {
  const activeCount = Number(dashboard.value.summary?.activeApplicationCount || 0)
  if (hasAcceptedOffer()) {
    return 'Applications are locked after accepting an offer.'
  }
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

function isProjectApplying(project) {
  return ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(applicationPhase(project?.application))
}

function isProjectLocked(project) {
  return ['REJECTED', 'OFFER_SENT', 'ACCEPTED'].includes(applicationPhase(project?.application))
}

function projectActionLabel(project) {
  const phase = applicationPhase(project?.application)
  if (phase === 'SUBMITTED') return 'View'
  if (phase === 'INTERVIEW_INVITED') return 'Interview'
  if (phase === 'INTERVIEW_CONFIRMED') return 'Confirmed'
  if (phase === 'INTERVIEW_DECLINED') return 'Declined'
  if (phase === 'REJECTED') return 'Rejected'
  if (phase === 'OFFER_SENT') return 'Offer'
  if (phase === 'ACCEPTED') return 'Accepted'
  if (!project?.application && hasAcceptedOffer()) return 'Locked'
  const status = project?.application?.status
  if (status === 'PENDING') return 'View'
  if (status === 'REJECTED') return 'Rejected'
  if (status === 'PROVISIONAL_ACCEPTED') return 'Offer'
  if (status === 'ACCEPTED') return 'Accepted'
  return 'Apply'
}

function isProjectActionDisabled(project) {
  if (isProjectLocked(project)) {
    return true
  }
  return !isProjectApplying(project) && !canSubmitNewApplication()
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

  if (isProjectLocked(project)) {
    return
  }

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
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Application submission failed.')
  } finally {
    submitting.value = false
  }
}

async function toggleFavorite(project) {
  try {
    const response = await api.delete(`/browse-projects/student/favorites/${project.projectCode}`)
    ElMessage.success(response.data?.message || 'Removed from favorites.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to remove favorite.')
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
  border: 1px solid #ffd1d1;
  background: #fff5f5;
  border-radius: 999px;
  padding: 6px 10px;
  cursor: pointer;
  color: #d23f31;
  font-size: 12px;
  font-weight: 800;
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

.empty-state {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 24px;
  display: grid;
  gap: 14px;
  justify-items: center;
  text-align: center;
}

.clearing-mode .primary-btn {
  background: #f57c00;
}

.clearing-mode .secondary-btn {
  background: #fff8e1;
  color: #f57c00;
}
</style>
