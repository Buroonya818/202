<template>
  <section class="workspace-page student-workspace">
    <header class="workspace-hero">
      <div class="hero-copy">
        <span class="eyebrow">Student Workspace</span>
        <h2>Project Studio</h2>
        <p>Your active project, supervisor feedback, final submissions, poster candidates, and exit requests live here.</p>
      </div>
      <button type="button" class="icon-button refresh-button" :disabled="loading" aria-label="Refresh workspace" @click="fetchWorkspace">
        <el-icon><Refresh /></el-icon>
      </button>
    </header>

    <div class="status-ribbon">
      <article class="ribbon-item tone-blue">
        <span>Project</span>
        <strong>{{ workspace.summary?.activeProjectCount ? 'Active' : 'None' }}</strong>
      </article>
      <article class="ribbon-item tone-peach">
        <span>Submission</span>
        <strong>{{ submissionSummary }}</strong>
      </article>
      <article class="ribbon-item tone-purple">
        <span>Poster</span>
        <strong>{{ posterSummary }}</strong>
      </article>
      <article class="ribbon-item tone-sage">
        <span>Exit</span>
        <strong>{{ workspace.summary?.pendingTerminationCount ? 'Pending' : 'Clear' }}</strong>
      </article>
    </div>

    <div v-if="loading" class="state-card">Loading workspace...</div>

    <div v-else-if="!activeProjects.length" class="state-card empty-workspace">
      <span class="eyebrow">No Active Project</span>
      <h3>No active project yet</h3>
      <p>You do not have an active project workspace at the moment.</p>
      <div class="state-actions">
        <router-link class="primary-btn" to="/student/hall">Browse Projects</router-link>
        <router-link class="secondary-btn" to="/student/tracker">View Applications</router-link>
      </div>
    </div>

    <section v-else class="project-stack">
      <article
        v-for="project in activeProjects"
        :key="project.memberId"
        class="workspace-card project-card"
        :class="{ completed: isCompleted(project), pending: project.memberStatus === 'PENDING_TERMINATION' }"
      >
        <div v-if="isCompleted(project)" class="stamp-overlay">
          <span>Completed</span>
        </div>

        <div v-if="project.memberStatus === 'PENDING_TERMINATION'" class="pending-overlay">
          <el-icon><Lock /></el-icon>
          <strong>Waiting for supervisor review</strong>
          <span>Your exit request is locked until a decision is made.</span>
        </div>

        <div class="card-top">
          <div class="project-title-block">
            <span class="eyebrow">{{ project.projectCode || 'Active Project' }}</span>
            <h3>{{ project.title }}</h3>
            <p>{{ project.description || 'No project description has been provided.' }}</p>
          </div>
          <span class="status-pill" :class="statusClass(project.closure?.closureStatus || project.memberStatus)">
            {{ project.closure?.closureStatus || project.memberStatus || 'ACTIVE' }}
          </span>
        </div>

        <div class="supervisor-strip">
          <div class="avatar-mark">{{ supervisorInitial(project) }}</div>
          <div>
            <span>Supervisor</span>
            <strong>{{ project.teacherName || project.teacher || 'Unassigned' }}</strong>
            <p>{{ [project.teacherDepartment, project.teacherEmail].filter(Boolean).join(' / ') || 'Contact details unavailable' }}</p>
          </div>
        </div>

        <div v-if="project.teacherFeedback" class="feedback-card">
          <span>Supervisor Feedback</span>
          <p>{{ project.teacherFeedback }}</p>
        </div>

        <div class="mini-status-grid">
          <div v-for="step in projectSteps(project)" :key="step.label" class="mini-status" :class="{ done: step.done, warn: step.warn }">
            <span class="status-dot"></span>
            <div>
              <strong>{{ step.label }}</strong>
              <p>{{ step.text }}</p>
            </div>
          </div>
        </div>

        <div class="workspace-grid">
          <section class="tool-card">
            <div>
              <span class="tool-label">Final Work</span>
              <h4>{{ artifactName(project.closure?.finalWork) }}</h4>
              <p>{{ project.closure?.canUpload ? 'Upload or replace the project work before closure.' : 'This section is read-only for the current stage.' }}</p>
            </div>
            <div class="action-row">
              <label class="secondary-btn" :class="{ disabled: !canUploadProject(project) }">
                Upload Work
                <input type="file" hidden :disabled="!canUploadProject(project)" @change="uploadArtifact(project, 'WORK', $event)" />
              </label>
              <a v-if="project.closure?.finalWork?.fileUrl" class="text-link" :href="project.closure.finalWork.fileUrl" target="_blank" rel="noreferrer">
                Open File
              </a>
            </div>
          </section>

          <section class="tool-card">
            <div>
              <span class="tool-label">Poster Candidate</span>
              <h4>{{ posterText(project) }}</h4>
              <p>{{ posterHelpText(project) }}</p>
            </div>
            <div class="action-row">
              <label class="secondary-btn" :class="{ disabled: !canUploadProject(project) }">
                Upload Poster
                <input type="file" hidden :disabled="!canUploadProject(project)" @change="uploadArtifact(project, 'POSTER', $event)" />
              </label>
              <a v-if="project.closure?.finalPoster?.fileUrl" class="text-link" :href="project.closure.finalPoster.fileUrl" target="_blank" rel="noreferrer">
                Open Poster
              </a>
            </div>
          </section>

          <section class="tool-card exit-card">
            <div>
              <span class="tool-label">Exit Request</span>
              <h4>{{ exitTitle(project) }}</h4>
              <p>{{ exitText(project) }}</p>
            </div>
            <button
              v-if="canRequestTermination(project)"
              type="button"
              class="danger-btn"
              @click="openTerminationDialog(project)"
            >
              {{ project.teacherFeedback ? 'Request Exit Again' : 'Request Exit' }}
            </button>
          </section>

          <section class="tool-card evaluation-card">
            <div>
              <span class="tool-label">Evaluation</span>
              <h4>{{ evaluationTitle(project) }}</h4>
              <p>{{ evaluationText(project) }}</p>
            </div>
            <button
              v-if="project.closure?.closureStatus === 'EVALUATION_OPEN'"
              type="button"
              class="primary-btn"
              :disabled="project.evaluation?.studentEvaluated"
              @click="openEvaluationDialog(project)"
            >
              {{ project.evaluation?.studentEvaluated ? 'Submitted' : 'Submit Evaluation' }}
            </button>
          </section>
        </div>
      </article>
    </section>

    <el-dialog v-model="terminationDialog" width="500px" title="Request Project Exit">
      <div class="dialog-copy">
        <h3>{{ selectedProject?.title }}</h3>
        <p>Supervisor approval is required before your seat can be released.</p>
      </div>
      <el-form label-position="top">
        <el-form-item label="Reason" :class="{ 'is-error': terminationError }">
          <el-input
            v-model="terminationReason"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
            @input="terminationError = false"
          />
          <div v-if="terminationError" class="error-msg">Reason is required.</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="terminationDialog = false">Cancel</el-button>
        <el-button type="danger" :loading="submittingTermination" @click="submitTermination">Submit</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="evaluationDialog" width="640px" title="Project Evaluation">
      <div class="dialog-copy">
        <h3>{{ selectedProject?.title }}</h3>
        <p>Your rating and written review are required.</p>
      </div>
      <el-form label-position="top">
        <el-form-item label="Teacher Rating" :class="{ 'is-error': evaluationError && !evaluationForm.rating }">
          <el-rate v-model="evaluationForm.rating" />
        </el-form-item>
        <el-form-item label="Written Review" :class="{ 'is-error': evaluationError && !evaluationForm.review.trim() }">
          <el-input v-model="evaluationForm.review" type="textarea" :rows="5" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="Workflow Feedback">
          <el-radio-group v-model="evaluationForm.survey.workflow">
            <el-radio label="Smooth">Smooth</el-radio>
            <el-radio label="Acceptable">Acceptable</el-radio>
            <el-radio label="Needs improvement">Needs improvement</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="Suggestions">
          <el-input v-model="evaluationForm.survey.suggestions" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="evaluationDialog = false">Cancel</el-button>
        <el-button type="primary" :loading="submittingEvaluation" @click="submitEvaluation">Submit</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Lock, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const loading = ref(false)
const workspace = ref({})
const activeProjects = computed(() => workspace.value.activeProjects || [])
const policy = computed(() => workspace.value.policy || {})

const terminationDialog = ref(false)
const terminationReason = ref('')
const terminationError = ref(false)
const submittingTermination = ref(false)
const evaluationDialog = ref(false)
const evaluationError = ref(false)
const submittingEvaluation = ref(false)
const selectedProject = ref(null)
const evaluationForm = reactive({
  rating: 0,
  review: '',
  survey: {
    workflow: '',
    suggestions: ''
  }
})

const submissionSummary = computed(() => {
  if (!activeProjects.value.length) return 'None'
  if (activeProjects.value.some((project) => project.closure?.finalWork)) return 'Submitted'
  return 'Pending'
})

const posterSummary = computed(() => {
  if (!activeProjects.value.length) return 'None'
  if (activeProjects.value.some((project) => project.closure?.posterPublished)) return 'Published'
  if (activeProjects.value.some((project) => project.closure?.finalPoster)) return 'Selected'
  return 'Pending'
})

async function fetchWorkspace() {
  loading.value = true
  try {
    const response = await api.get('/flow/student/workspace')
    workspace.value = response.data?.data || {}
  } catch (error) {
    workspace.value = {}
    ElMessage.error(error.response?.data?.message || 'Failed to load workspace.')
  } finally {
    loading.value = false
  }
}

function statusClass(status = '') {
  return String(status || 'active').toLowerCase().replaceAll('_', '-')
}

function supervisorInitial(project) {
  return String(project.teacherName || project.teacher || 'S').trim().slice(0, 1).toUpperCase()
}

function isCompleted(project) {
  return project?.closure?.closureStatus === 'COMPLETED' || project?.projectStatus === 'COMPLETED'
}

function canUploadProject(project) {
  return !!project?.closure?.canUpload && project.memberStatus !== 'PENDING_TERMINATION' && !isCompleted(project)
}

function artifactName(artifact) {
  return artifact?.originalFilename || artifact?.fileUrl || 'No file selected'
}

function posterText(project) {
  const closure = project.closure || {}
  if (closure.posterPublished) return artifactName(closure.finalPoster)
  if (closure.posterPublishDecision === false) return 'Teacher chose not to publish a poster.'
  return artifactName(closure.finalPoster)
}

function posterHelpText(project) {
  const closure = project.closure || {}
  if (closure.posterPublished) return 'This poster is published by your supervisor.'
  if (closure.posterPublishDecision === false) return 'The poster will remain private for this project.'
  if (closure.finalPoster) return 'A poster candidate is selected for supervisor review.'
  return 'Upload a poster candidate for supervisor selection.'
}

function exitTitle(project) {
  if (project.memberStatus === 'PENDING_TERMINATION') return 'Request Submitted'
  if (project.teacherFeedback) return 'Feedback Received'
  if (project.canRequestTermination) return 'No Active Request'
  return 'Locked'
}

function exitText(project) {
  if (project.memberStatus === 'PENDING_TERMINATION') return 'Your request is waiting for supervisor review.'
  if (project.teacherFeedback) return 'Your previous request was rejected. You can submit a new reason if needed.'
  if (project.canRequestTermination) return 'You can request to leave this project before the collection round opens.'
  return 'Exit requests are not available during this stage.'
}

function evaluationTitle(project) {
  if (project.closure?.closureStatus === 'COMPLETED') return 'Archived'
  if (project.evaluation?.studentEvaluated) return 'Submitted'
  if (project.closure?.closureStatus === 'EVALUATION_OPEN') return 'Required'
  return 'Locked'
}

function evaluationText(project) {
  if (project.closure?.closureStatus === 'COMPLETED') return 'The project record is complete and read-only.'
  if (project.evaluation?.studentEvaluated) return 'Your evaluation has been submitted.'
  if (project.closure?.closureStatus === 'EVALUATION_OPEN') return 'Submit your final project evaluation.'
  return 'Evaluation opens after the supervisor starts the closure stage.'
}

function projectSteps(project) {
  const closure = project.closure || {}
  const status = closure.closureStatus
  return [
    { label: 'Project', text: project.projectStatus || 'Active', done: project.memberStatus === 'ACTIVE' },
    { label: 'Work', text: closure.finalWork ? 'Submitted' : 'Pending', done: !!closure.finalWork },
    {
      label: 'Poster',
      text: closure.posterPublished ? 'Published' : closure.finalPoster ? 'Selected' : closure.posterPublishDecision === false ? 'Private' : 'Pending',
      done: !!closure.finalPoster || closure.posterPublishDecision === false
    },
    {
      label: 'Exit',
      text: project.memberStatus === 'PENDING_TERMINATION' ? 'Pending' : 'Clear',
      done: project.memberStatus !== 'PENDING_TERMINATION',
      warn: project.memberStatus === 'PENDING_TERMINATION'
    },
    {
      label: 'Evaluation',
      text: status === 'EVALUATION_OPEN' ? 'Open' : status === 'COMPLETED' ? 'Completed' : 'Locked',
      done: status === 'COMPLETED',
      warn: status === 'EVALUATION_OPEN' && !project.evaluation?.studentEvaluated
    }
  ]
}

function canRequestTermination(project) {
  return project?.memberStatus === 'ACTIVE'
    && project?.canRequestTermination
    && !policy.value.secondRoundEnabled
}

async function uploadArtifact(project, artifactType, event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return

  const formData = new FormData()
  formData.append('artifactType', artifactType)
  formData.append('file', file)
  try {
    await api.post(`/flow/student/workspace/projects/${project.projectCode}/artifacts`, formData)
    ElMessage.success('Artifact uploaded.')
    await fetchWorkspace()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Artifact upload failed.')
  }
}

function openTerminationDialog(project) {
  selectedProject.value = project
  terminationReason.value = ''
  terminationError.value = false
  terminationDialog.value = true
}

async function submitTermination() {
  if (!terminationReason.value.trim()) {
    terminationError.value = true
    return
  }
  submittingTermination.value = true
  try {
    const response = await api.post(`/flow/student/members/${selectedProject.value.memberId}/termination-request`, {
      reason: terminationReason.value.trim()
    })
    ElMessage.success(response.data?.message || 'Exit request submitted.')
    terminationDialog.value = false
    await fetchWorkspace()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Exit request failed.')
  } finally {
    submittingTermination.value = false
  }
}

function openEvaluationDialog(project) {
  selectedProject.value = project
  evaluationForm.rating = project.evaluation?.studentRating || 0
  evaluationForm.review = project.evaluation?.studentReview || ''
  evaluationForm.survey.workflow = project.evaluation?.studentSurvey?.workflow || ''
  evaluationForm.survey.suggestions = project.evaluation?.studentSurvey?.suggestions || ''
  evaluationError.value = false
  evaluationDialog.value = true
}

async function submitEvaluation() {
  if (!evaluationForm.rating || !evaluationForm.review.trim()) {
    evaluationError.value = true
    return
  }
  submittingEvaluation.value = true
  try {
    const response = await api.post(`/flow/student/workspace/projects/${selectedProject.value.projectCode}/evaluation`, {
      rating: evaluationForm.rating,
      review: evaluationForm.review.trim(),
      survey: { ...evaluationForm.survey }
    })
    ElMessage.success(response.data?.message || 'Evaluation submitted.')
    evaluationDialog.value = false
    await fetchWorkspace()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Evaluation submission failed.')
  } finally {
    submittingEvaluation.value = false
  }
}

onMounted(fetchWorkspace)
</script>

<style scoped>
.workspace-page {
  --page-bg: #f5f6fa;
  --surface: #ffffff;
  --surface-soft: #fafafe;
  --surface-warm: #fff8f8;
  --border: #ebebf2;
  --border-strong: #dedfeb;
  --text: #1f2452;
  --heading: #23306b;
  --muted: #7d8198;
  --soft: #9a9db1;
  --coral: #ff6767;
  --coral-soft: #fff1f1;
  --blue: #4a78ff;
  --blue-soft: #eef4ff;
  --purple: #8d5cff;
  --purple-soft: #f4edff;
  --sage: #4f8a62;
  --sage-soft: #edf6ef;
  --warning: #e98a2f;
  --warning-soft: #fff3e8;
  --danger: #e05656;
  --danger-soft: #ffeef0;
  --shadow: 0 14px 28px rgba(36, 49, 104, 0.06);
  display: grid;
  gap: 22px;
  color: var(--text);
}

.workspace-hero {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
  padding: 24px;
  border: 1px solid var(--border);
  border-radius: 22px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(255, 241, 241, 0.84)),
    repeating-linear-gradient(90deg, rgba(255, 103, 103, 0.06) 0 1px, transparent 1px 26px);
  box-shadow: var(--shadow);
}

.hero-copy {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.eyebrow,
.tool-label,
.ribbon-item span,
.feedback-card span {
  color: var(--coral);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0;
  text-transform: uppercase;
}

.workspace-hero h2,
.project-title-block h3,
.state-card h3,
.tool-card h4,
.supervisor-strip strong {
  margin: 0;
  color: var(--heading);
}

.workspace-hero h2 {
  font-size: 38px;
  line-height: 1.08;
  font-weight: 800;
}

.workspace-hero p,
.project-title-block p,
.state-card p,
.tool-card p,
.supervisor-strip p,
.mini-status p,
.feedback-card p {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
}

.status-ribbon {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.ribbon-item,
.workspace-card,
.state-card,
.tool-card,
.feedback-card,
.mini-status {
  border: 1px solid var(--border);
  background: var(--surface);
  border-radius: 22px;
}

.ribbon-item {
  display: grid;
  gap: 10px;
  min-height: 112px;
  padding: 20px;
}

.ribbon-item strong {
  color: var(--heading);
  font-size: 26px;
  line-height: 1;
}

.ribbon-item.tone-blue {
  background: var(--blue-soft);
}

.ribbon-item.tone-peach {
  background: #fff1ea;
}

.ribbon-item.tone-purple {
  background: var(--purple-soft);
}

.ribbon-item.tone-sage {
  background: var(--sage-soft);
}

.project-stack {
  display: grid;
  gap: 20px;
}

.workspace-card {
  position: relative;
  overflow: hidden;
  display: grid;
  gap: 18px;
  padding: 24px;
  box-shadow: var(--shadow);
}

.project-card {
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(252, 252, 255, 0.98)),
    repeating-linear-gradient(0deg, rgba(235, 235, 242, 0.62) 0 1px, transparent 1px 34px);
}

.project-card.completed {
  border-color: #cfe2d5;
}

.project-card.pending {
  border-color: #ffd4d4;
}

.card-top,
.supervisor-strip,
.action-row,
.state-actions {
  display: flex;
  gap: 14px;
}

.card-top {
  justify-content: space-between;
  align-items: flex-start;
}

.project-title-block {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.project-title-block h3 {
  font-size: 24px;
  line-height: 1.25;
}

.status-pill {
  flex: 0 0 auto;
  border-radius: 999px;
  padding: 8px 12px;
  color: var(--blue);
  background: var(--blue-soft);
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

.status-pill.completed {
  color: var(--sage);
  background: var(--sage-soft);
}

.status-pill.pending-termination,
.status-pill.evaluation-open {
  color: var(--warning);
  background: var(--warning-soft);
}

.supervisor-strip {
  align-items: center;
  padding: 14px;
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface-soft);
}

.supervisor-strip span {
  display: block;
  margin-bottom: 3px;
  color: var(--soft);
  font-size: 12px;
  font-weight: 800;
  text-transform: uppercase;
}

.avatar-mark {
  width: 46px;
  height: 46px;
  flex: 0 0 auto;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--coral-soft);
  color: var(--coral);
  font-weight: 900;
}

.feedback-card {
  padding: 16px;
  border-left: 5px solid var(--coral);
  background: linear-gradient(180deg, #fff8f8 0%, #ffffff 100%);
}

.feedback-card span {
  display: block;
  margin-bottom: 8px;
}

.mini-status-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
}

.mini-status {
  min-width: 0;
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 12px;
  background: rgba(250, 250, 254, 0.88);
}

.status-dot {
  width: 10px;
  height: 10px;
  margin-top: 5px;
  border-radius: 50%;
  background: #c7c9d6;
  flex: 0 0 auto;
}

.mini-status.done .status-dot {
  background: var(--sage);
}

.mini-status.warn .status-dot {
  background: var(--warning);
}

.mini-status strong {
  display: block;
  color: var(--heading);
  font-size: 13px;
}

.mini-status p {
  font-size: 12px;
  overflow-wrap: anywhere;
}

.workspace-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.tool-card {
  display: grid;
  align-content: space-between;
  gap: 18px;
  min-height: 190px;
  padding: 18px;
}

.tool-card h4 {
  margin-top: 8px;
  font-size: 18px;
  line-height: 1.3;
  overflow-wrap: anywhere;
}

.exit-card {
  background: linear-gradient(180deg, #fffafa 0%, #ffffff 100%);
}

.evaluation-card {
  background: linear-gradient(180deg, #f8fbff 0%, #ffffff 100%);
}

.primary-btn,
.secondary-btn,
.danger-btn,
.icon-button,
.text-link {
  border: 1px solid transparent;
  border-radius: 12px;
  padding: 10px 16px;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  text-decoration: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: transform 0.18s ease, background 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}

.primary-btn:hover,
.secondary-btn:hover,
.danger-btn:hover,
.icon-button:hover,
.text-link:hover {
  transform: translateY(-1px);
}

.primary-btn {
  background: var(--coral);
  color: #ffffff;
  box-shadow: 0 10px 22px rgba(255, 103, 103, 0.18);
}

.secondary-btn,
.icon-button {
  background: var(--coral-soft);
  color: var(--coral);
  border-color: #ffd4d4;
}

.danger-btn {
  width: fit-content;
  background: var(--danger-soft);
  color: var(--danger);
  border-color: #ffd2d8;
}

.text-link {
  padding-inline: 0;
  color: var(--coral);
  background: transparent;
}

.secondary-btn.disabled,
button:disabled {
  opacity: 0.52;
  cursor: not-allowed;
}

.state-card {
  display: grid;
  gap: 12px;
  padding: 28px;
  text-align: left;
  border-style: dashed;
  background: var(--surface);
}

.empty-workspace h3 {
  font-size: 28px;
}

.state-actions,
.action-row {
  flex-wrap: wrap;
}

.stamp-overlay {
  position: absolute;
  right: 22px;
  bottom: 18px;
  z-index: 0;
  pointer-events: none;
  opacity: 0.16;
  transform: rotate(-12deg);
}

.stamp-overlay span {
  display: block;
  border: 4px solid var(--sage);
  border-radius: 18px;
  padding: 10px 20px;
  color: var(--sage);
  font-size: 30px;
  font-weight: 900;
  text-transform: uppercase;
}

.pending-overlay {
  position: absolute;
  inset: 0;
  z-index: 5;
  display: grid;
  place-items: center;
  align-content: center;
  gap: 10px;
  padding: 22px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(4px);
  color: var(--warning);
  text-align: center;
}

.pending-overlay .el-icon {
  font-size: 42px;
}

.pending-overlay strong {
  color: var(--heading);
  font-size: 20px;
}

.pending-overlay span {
  color: var(--muted);
}

.dialog-copy {
  display: grid;
  gap: 6px;
  margin-bottom: 16px;
}

.dialog-copy h3 {
  margin: 0;
  color: var(--heading);
}

.dialog-copy p {
  margin: 0;
  color: var(--muted);
}

.error-msg {
  color: var(--danger);
  font-size: 12px;
  margin-top: 4px;
}

@media (max-width: 1180px) {
  .workspace-grid,
  .status-ribbon {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .mini-status-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .workspace-hero,
  .card-top {
    flex-direction: column;
  }

  .workspace-hero h2 {
    font-size: 30px;
  }

  .workspace-grid,
  .status-ribbon,
  .mini-status-grid {
    grid-template-columns: 1fr;
  }

  .workspace-card {
    padding: 18px;
  }

  .stamp-overlay span {
    font-size: 22px;
  }
}
</style>
