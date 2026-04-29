<template>
  <section class="workspace-page workspace-student">
    <header class="workspace-hero">
      <div class="hero-copy">
        <span class="eyebrow">Student Workspace</span>
        <h2>Project Workbench</h2>
        <p>Track accepted projects, exit requests, final artifacts, and closure evaluation from one focused place.</p>
      </div>
      <button type="button" class="icon-button refresh-button" :disabled="loading" aria-label="Refresh workspace" @click="fetchWorkspace">
        <el-icon><Refresh /></el-icon>
      </button>
    </header>

    <div class="summary-row">
      <article class="metric-card" data-tone="project">
        <span>Accepted Projects</span>
        <strong>{{ workspace.summary?.activeProjectCount || 0 }}</strong>
        <small>Active seats in your workspace</small>
      </article>
      <article class="metric-card" data-tone="exit">
        <span>Pending Exits</span>
        <strong>{{ workspace.summary?.pendingTerminationCount || 0 }}</strong>
        <small>Awaiting supervisor decision</small>
      </article>
      <article class="metric-card" data-tone="round">
        <span>Recruitment Round</span>
        <strong>{{ policy.secondRoundEnabled ? 'Open' : 'Normal' }}</strong>
        <small>{{ policy.secondRoundEnabled ? 'Collection round is active' : 'Normal application flow' }}</small>
      </article>
    </div>

    <div v-if="loading" class="empty-state state-panel">Loading workspace...</div>
    <div v-else-if="!activeProjects.length" class="empty-state state-panel">
      No accepted project is currently attached to your workspace.
    </div>

    <article v-for="project in activeProjects" :key="project.memberId" class="project-card workspace-record">
      <div v-if="project.memberStatus === 'PENDING_TERMINATION'" class="pending-overlay">
        <el-icon><Lock /></el-icon>
        <strong>Awaiting Supervisor Approval</strong>
      </div>

      <div class="project-head">
        <div>
          <span class="record-kicker">{{ project.projectCode || 'Active project' }}</span>
          <h3>{{ project.title }}</h3>
          <p>{{ project.description || 'No description provided.' }}</p>
        </div>
        <span class="status-pill" :class="statusClass(project.closure?.closureStatus || project.memberStatus)">
          {{ project.closure?.closureStatus || project.memberStatus || 'ACTIVE' }}
        </span>
      </div>

      <div class="status-track">
        <div v-for="step in projectSteps(project)" :key="step.label" class="track-step" :class="{ done: step.done, warn: step.warn }">
          <span></span>
          <strong>{{ step.label }}</strong>
          <small>{{ step.text }}</small>
        </div>
      </div>

      <div class="info-grid">
        <section class="info-panel">
          <h4>Supervisor</h4>
          <p class="strong">{{ project.teacherName || project.teacher || 'Unassigned' }}</p>
          <p>{{ project.teacherDepartment || 'Department not set' }}</p>
          <p>{{ project.teacherEmail || 'Email hidden' }}</p>
        </section>

        <section class="info-panel">
          <h4>Final Work</h4>
          <p>{{ artifactName(project.closure?.finalWork) }}</p>
          <div class="action-row">
            <label class="secondary-btn" :class="{ disabled: !project.closure?.canUpload }">
              Upload Work
              <input type="file" hidden :disabled="!project.closure?.canUpload" @change="uploadArtifact(project, 'WORK', $event)" />
            </label>
            <a v-if="project.closure?.finalWork?.fileUrl" class="link-btn" :href="project.closure.finalWork.fileUrl" target="_blank" rel="noreferrer">
              Open
            </a>
          </div>
        </section>

        <section class="info-panel">
          <h4>Poster</h4>
          <p>{{ posterText(project) }}</p>
          <div class="action-row">
            <label class="secondary-btn" :class="{ disabled: !project.closure?.canUpload }">
              Upload Poster
              <input type="file" hidden :disabled="!project.closure?.canUpload" @change="uploadArtifact(project, 'POSTER', $event)" />
            </label>
            <a v-if="project.closure?.finalPoster?.fileUrl" class="link-btn" :href="project.closure.finalPoster.fileUrl" target="_blank" rel="noreferrer">
              Open
            </a>
          </div>
        </section>

        <section class="info-panel">
          <h4>Exit</h4>
          <p v-if="project.teacherFeedback" class="danger-text">{{ project.teacherFeedback }}</p>
          <p v-else>{{ exitText(project) }}</p>
          <button
            v-if="canRequestTermination(project)"
            type="button"
            class="danger-btn"
            @click="openTerminationDialog(project)"
          >
            Request Exit
          </button>
        </section>
      </div>

      <div v-if="project.closure?.closureStatus === 'EVALUATION_OPEN'" class="evaluation-panel">
        <div>
          <h4>Project Evaluation</h4>
          <p>{{ project.evaluation?.studentEvaluated ? 'Submitted' : 'Required before project completion.' }}</p>
        </div>
        <button
          type="button"
          class="primary-btn"
          :disabled="project.evaluation?.studentEvaluated"
          @click="openEvaluationDialog(project)"
        >
          {{ project.evaluation?.studentEvaluated ? 'Submitted' : 'Submit Evaluation' }}
        </button>
      </div>
    </article>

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

function artifactName(artifact) {
  return artifact?.originalFilename || artifact?.fileUrl || 'No final artifact selected'
}

function posterText(project) {
  const closure = project.closure || {}
  if (closure.posterPublished) return artifactName(closure.finalPoster)
  if (closure.posterPublishDecision === false) return 'Teacher chose not to publish a poster.'
  return artifactName(closure.finalPoster)
}

function exitText(project) {
  if (project.memberStatus === 'PENDING_TERMINATION') return 'Request pending supervisor decision.'
  if (project.canRequestTermination) return 'No exit request submitted.'
  return 'Exit request is locked for this stage.'
}

function projectSteps(project) {
  const closure = project.closure || {}
  const status = closure.closureStatus
  return [
    { label: 'Project', text: project.projectStatus || 'ACTIVE', done: project.memberStatus === 'ACTIVE' },
    { label: 'Submission', text: closure.finalWork ? 'Final work selected' : 'Collecting', done: !!closure.finalWork },
    {
      label: 'Poster',
      text: closure.finalPoster ? 'Poster selected' : closure.posterPublishDecision === false ? 'No publication' : 'Pending',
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
    ElMessage.success(response.data?.message || 'Termination request submitted.')
    terminationDialog.value = false
    await fetchWorkspace()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Termination request failed.')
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
  --surface: #fffdf9;
  --surface-soft: #f8f1e8;
  --surface-quiet: #fcf8f2;
  --border: #e6dac9;
  --border-strong: #d7c6b1;
  --text: #19243e;
  --muted: #70766f;
  --soft-text: #9a8876;
  --primary: #263f66;
  --accent: #d75d43;
  --accent-soft: #fff0e8;
  --success: #2f7d62;
  --warning: #a66715;
  --danger: #b53a32;
  --shadow: 0 16px 34px rgba(64, 46, 31, 0.08);
  display: grid;
  gap: 18px;
  color: var(--text);
}

.workspace-hero {
  position: relative;
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
  padding: 22px;
  border: 1px solid var(--border);
  border-left: 6px solid var(--accent);
  border-radius: 8px;
  background:
    linear-gradient(135deg, rgba(255, 253, 249, 0.96), rgba(248, 241, 232, 0.9)),
    repeating-linear-gradient(90deg, rgba(38, 63, 102, 0.04) 0 1px, transparent 1px 24px);
  box-shadow: var(--shadow);
}

.hero-copy {
  display: grid;
  gap: 7px;
  min-width: 0;
}

.eyebrow,
.record-kicker {
  color: var(--accent);
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0;
  text-transform: uppercase;
}

.workspace-hero h2,
.project-head h3,
.info-panel h4,
.evaluation-panel h4,
.dialog-copy h3 {
  margin: 0;
  color: var(--text);
}

.workspace-hero h2 {
  font-size: 30px;
  line-height: 1.1;
  font-weight: 800;
}

.workspace-hero p,
.project-head p,
.info-panel p,
.evaluation-panel p,
.dialog-copy p {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
}

.summary-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.metric-card,
.project-card,
.info-panel,
.evaluation-panel,
.empty-state {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
}

.metric-card {
  position: relative;
  padding: 16px;
  display: grid;
  gap: 7px;
  overflow: hidden;
}

.metric-card::before {
  content: "";
  position: absolute;
  inset: 0 auto 0 0;
  width: 5px;
  background: var(--primary);
}

.metric-card[data-tone="exit"]::before {
  background: var(--warning);
}

.metric-card[data-tone="round"]::before {
  background: var(--accent);
}

.metric-card strong {
  color: var(--text);
  font-size: 26px;
  line-height: 1;
}

.metric-card span,
.metric-card small {
  color: var(--muted);
  font-size: 13px;
  line-height: 1.35;
}

.metric-card span {
  font-weight: 900;
  color: var(--soft-text);
  text-transform: uppercase;
}

.project-card {
  position: relative;
  padding: 20px;
  display: grid;
  gap: 16px;
  overflow: hidden;
  box-shadow: var(--shadow);
}

.workspace-record {
  background:
    linear-gradient(180deg, rgba(255, 253, 249, 0.98), rgba(252, 248, 242, 0.98)),
    repeating-linear-gradient(0deg, rgba(215, 198, 177, 0.18) 0 1px, transparent 1px 34px);
}

.project-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
}

.project-head h3 {
  margin-top: 4px;
  font-size: 22px;
  line-height: 1.25;
}

.status-pill {
  height: fit-content;
  padding: 6px 10px;
  border-radius: 999px;
  background: #e9eef6;
  color: var(--primary);
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

.status-pill.completed {
  background: #e7f5ef;
  color: var(--success);
}

.status-pill.pending-termination,
.status-pill.evaluation-open {
  background: #fff3df;
  color: var(--warning);
}

.status-track {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 8px;
}

.track-step {
  min-width: 0;
  background: rgba(248, 241, 232, 0.72);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 11px;
  display: grid;
  gap: 5px;
}

.track-step span {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #b8ad9f;
}

.track-step.done span {
  background: var(--success);
}

.track-step.warn span {
  background: var(--warning);
}

.track-step strong,
.track-step small {
  min-width: 0;
  overflow-wrap: anywhere;
}

.track-step strong {
  color: var(--text);
  font-size: 13px;
}

.track-step small {
  color: var(--muted);
  font-size: 12px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.info-panel {
  padding: 14px;
  background: rgba(255, 253, 249, 0.78);
}

.info-panel h4 {
  font-size: 14px;
  text-transform: uppercase;
  color: var(--primary);
}

.strong {
  color: var(--text);
  font-weight: 800;
}

.action-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 12px;
}

.primary-btn,
.secondary-btn,
.danger-btn,
.link-btn,
.icon-button {
  border: 1px solid transparent;
  border-radius: 8px;
  padding: 9px 13px;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  text-decoration: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  transition: transform 0.16s ease, background 0.16s ease, border-color 0.16s ease, box-shadow 0.16s ease;
}

.primary-btn:hover,
.secondary-btn:hover,
.danger-btn:hover,
.link-btn:hover,
.icon-button:hover {
  transform: translateY(-1px);
}

.primary-btn {
  background: var(--primary);
  color: white;
  box-shadow: 0 10px 20px rgba(38, 63, 102, 0.16);
}

.secondary-btn,
.link-btn,
.icon-button {
  background: var(--surface-soft);
  color: var(--primary);
  border-color: var(--border);
}

.danger-btn {
  margin-top: 12px;
  color: var(--danger);
  background: #fff0ec;
  border-color: #f0c5bc;
}

.secondary-btn.disabled,
button:disabled {
  opacity: 0.52;
  cursor: not-allowed;
}

.danger-text,
.error-msg {
  color: var(--danger);
}

.evaluation-panel {
  padding: 14px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  background: #f7fbf6;
  border-color: #cfe2d5;
}

.empty-state {
  padding: 22px;
  color: var(--muted);
  text-align: center;
}

.state-panel {
  border-style: dashed;
  background: rgba(255, 253, 249, 0.82);
}

.pending-overlay {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: grid;
  place-items: center;
  align-content: center;
  gap: 10px;
  background: rgba(255, 253, 249, 0.88);
  backdrop-filter: blur(2px);
  color: var(--warning);
  text-align: center;
}

.pending-overlay strong {
  font-size: 18px;
}

@media (max-width: 1080px) {
  .info-grid,
  .status-track {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .summary-row,
  .info-grid,
  .status-track {
    grid-template-columns: 1fr;
  }

  .workspace-hero,
  .project-head,
  .evaluation-panel {
    flex-direction: column;
  }

  .workspace-hero {
    padding: 18px;
  }
}
</style>
