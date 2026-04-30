<template>
  <section class="project-workspace">
    <header class="workspace-hero project-hero">
      <button type="button" class="icon-button" aria-label="Back to teacher workspace" @click="router.push('/teacher/workspace')">
        <el-icon><ArrowLeft /></el-icon>
      </button>
      <div class="hero-copy">
        <span class="eyebrow">Project Workspace</span>
        <h2>{{ project.title || 'Project Workspace' }}</h2>
        <p>{{ project.projectCode || projectCode }} / {{ project.currentMembers || 0 }} of {{ project.capacity || 0 }} members</p>
      </div>
      <button type="button" class="icon-button refresh-button" :disabled="loading" aria-label="Refresh project workspace" @click="fetchProject">
        <el-icon><Refresh /></el-icon>
      </button>
    </header>

    <div v-if="loading" class="state-card">Loading project workspace...</div>

    <template v-else>
      <div class="closure-strip">
        <article class="metric-card tone-purple">
          <span>Closure</span>
          <strong>{{ closure.closureStatus || 'Open' }}</strong>
        </article>
        <article class="metric-card tone-peach">
          <span>Final Work</span>
          <strong>{{ closure.finalWork ? 'Selected' : 'Pending' }}</strong>
        </article>
        <article class="metric-card tone-blue">
          <span>Poster</span>
          <strong>{{ posterState }}</strong>
        </article>
        <article class="metric-card tone-sage">
          <span>Evaluation</span>
          <strong>{{ closure.studentEvaluationCompletedCount || 0 }} / {{ closure.activeMemberCount || 0 }}</strong>
        </article>
      </div>

      <div class="hub-tabs-wrapper">
        <div class="hub-tabs" role="tablist" aria-label="Project workspace sections">
          <button
            type="button"
            class="tab-btn"
            :class="{ active: activeTab === 'members' }"
            role="tab"
            :aria-selected="activeTab === 'members'"
            @click="activeTab = 'members'"
          >
            Team Members
          </button>
          <button
            type="button"
            class="tab-btn"
            :class="{ active: activeTab === 'closure' }"
            role="tab"
            :aria-selected="activeTab === 'closure'"
            @click="activeTab = 'closure'"
          >
            Project Closure
          </button>
        </div>
      </div>

      <transition name="fade-slide" mode="out-in">
        <section v-if="activeTab === 'members'" key="members" class="tab-content-area">
          <div v-if="!teamMembers.length" class="state-card">No members are currently attached to this project.</div>

          <div v-else class="member-grid">
            <article
              v-for="member in teamMembers"
              :key="member.memberId"
              class="member-card"
              :class="{ warning: member.status === 'PENDING_TERMINATION', completed: member.evaluation?.teacherEvaluated && closure.closureStatus === 'COMPLETED' }"
            >
              <div v-if="member.evaluation?.teacherEvaluated && closure.closureStatus === 'COMPLETED'" class="stamp-overlay small">
                <span>Completed</span>
              </div>

              <div class="member-head">
                <div class="member-profile">
                  <div class="avatar-mark">{{ memberInitial(member) }}</div>
                  <div>
                    <h3>{{ member.studentName }}</h3>
                    <p>{{ member.studentNo || member.studentId || 'Student ID unavailable' }}</p>
                  </div>
                </div>
                <span class="status-pill" :class="statusClass(member.status)">
                  {{ member.status || 'ACTIVE' }}
                </span>
              </div>

              <div class="member-facts">
                <div>
                  <span>Academic Profile</span>
                  <strong>{{ [member.department, member.major, member.grade].filter(Boolean).join(' / ') || 'Profile unavailable' }}</strong>
                </div>
                <div>
                  <span>Project Role</span>
                  <strong>{{ member.role || 'Member' }}</strong>
                </div>
              </div>

              <div v-if="member.status === 'PENDING_TERMINATION'" class="notice-box">
                <span>Exit Request</span>
                <p>{{ member.terminationReason || 'No reason provided.' }}</p>
                <button type="button" class="primary-btn" :disabled="!member.canDecideTermination" @click="openTerminationDialog(member)">
                  Review Request
                </button>
              </div>

              <div v-if="closure.closureStatus === 'EVALUATION_OPEN'" class="evaluation-box">
                <div>
                  <span>Teacher Evaluation</span>
                  <strong>{{ member.evaluation?.teacherEvaluated ? 'Submitted' : 'Required' }}</strong>
                </div>
                <button
                  type="button"
                  class="secondary-btn"
                  :disabled="member.evaluation?.teacherEvaluated"
                  @click="openTeacherEvaluation(member)"
                >
                  {{ member.evaluation?.teacherEvaluated ? 'Submitted' : 'Evaluate' }}
                </button>
              </div>
            </article>
          </div>
        </section>

        <section v-else key="closure" class="tab-content-area">
          <div class="closure-layout">
            <ProjectOutcomePanel
              eyebrow="Shared Outcome"
              title="Final Showcase"
              description="This single poster and 300-character summary are shared with students and can be published to the project detail page."
              :poster-url="closure.posterUrl || ''"
              :poster-filename="closure.posterOriginalFilename || ''"
              :poster-updated-by="closure.posterUpdatedByName || ''"
              :poster-updated-at="closure.posterUpdatedAt || ''"
              :project-summary="closure.projectSummary || ''"
              :summary-updated-by="closure.summaryUpdatedByName || ''"
              :summary-updated-at="closure.summaryUpdatedAt || ''"
              :published="!!closure.posterPublished"
              :publication-decision="closure.posterPublishDecision"
              :editable="true"
              :upload-disabled="!closure.canUpload"
              :uploading-poster="uploadingPoster"
              :saving-summary="savingSummary"
              poster-empty-title="No outcome poster uploaded"
              poster-empty-text="Upload the shared final poster before publishing the project outcome."
              summary-empty-text="No project summary has been added yet."
              summary-placeholder="Summarize the final project result in 300 characters or fewer."
              @upload-poster="uploadPoster"
              @save-summary="saveProjectSummary"
            />

            <section class="panel artifact-panel">
              <div class="panel-head">
                <div>
                  <span class="eyebrow">Artifacts</span>
                  <h3>Final Work</h3>
                  <p>Upload and select the final project work before closure.</p>
                </div>
                <div class="action-row">
                  <label class="secondary-btn" :class="{ disabled: !closure.canUpload }">
                    Upload Work
                    <input type="file" hidden :disabled="!closure.canUpload" @change="uploadArtifact('WORK', $event)" />
                  </label>
                </div>
              </div>

              <div class="artifact-columns">
                <div class="artifact-column">
                  <h4>Work Files</h4>
                  <div v-if="!(closure.workArtifacts || []).length" class="mini-empty">No work files uploaded.</div>
                  <div v-for="artifact in closure.workArtifacts || []" :key="artifact.artifactId" class="artifact-row" :class="{ selected: artifact.finalArtifact }">
                    <div>
                      <strong>{{ artifact.originalFilename || artifact.fileUrl }}</strong>
                      <span>{{ artifact.finalArtifact ? 'Final Work' : artifact.status }}</span>
                    </div>
                    <div class="row-actions">
                      <a :href="artifact.fileUrl" target="_blank" rel="noreferrer">Open</a>
                      <button type="button" class="link-button" :disabled="artifact.finalArtifact || !closure.canUpload" @click="selectFinalArtifact(artifact)">
                        Select
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </section>

            <section class="panel closure-card-grid">
              <article class="closure-task poster-task">
                <span class="eyebrow">Poster Publication</span>
                <h3>{{ posterState }}</h3>
                <p>The shared outcome poster is private until you explicitly publish it.</p>
                <div class="action-row">
                  <button type="button" class="secondary-btn" :disabled="!closure.canUpload || !closure.posterUrl" @click="decidePoster(true)">
                    Publish Outcome
                  </button>
                  <button type="button" class="ghost-btn" :disabled="!closure.canUpload" @click="decidePoster(false)">
                    Keep Private
                  </button>
                </div>
              </article>

              <article class="closure-task survey-task">
                <span class="eyebrow">Closure Survey</span>
                <h3>Internal Handover Notes</h3>
                <p>Keep supervisor-only notes separate from the public outcome summary.</p>
                <div class="survey-grid">
                  <el-input v-model="surveyForm.handoverNotes" type="textarea" :rows="4" placeholder="Handover notes" />
                </div>
                <button type="button" class="secondary-btn" :disabled="closure.closureStatus === 'COMPLETED'" @click="saveSurvey">
                  Save Survey
                </button>
              </article>

              <article class="closure-task finalize-task">
                <span class="eyebrow">Final Stage</span>
                <h3>Open Evaluation Stage</h3>
                <p>Locks closure prerequisites and asks active members to complete final evaluation.</p>
                <button type="button" class="primary-btn" :disabled="!closure.canOpenEvaluation" @click="openEvaluationStage">
                  Open Evaluation
                </button>
              </article>
            </section>
          </div>
        </section>
      </transition>
    </template>

    <el-dialog v-model="terminationDialog" width="560px" title="Review Exit Request">
      <div class="dialog-copy">
        <h3>{{ selectedMember?.studentName }}</h3>
        <p>{{ selectedMember?.terminationReason || 'No reason provided.' }}</p>
      </div>
      <el-form label-position="top">
        <el-form-item label="Feedback for rejection">
          <el-input v-model="terminationFeedback" type="textarea" :rows="4" maxlength="1000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="terminationDialog = false">Cancel</el-button>
        <el-button type="danger" plain :loading="submittingTermination" @click="decideTermination(false)">Reject Exit</el-button>
        <el-button type="primary" :loading="submittingTermination" @click="decideTermination(true)">Approve Exit</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="teacherEvaluationDialog" width="620px" title="Teacher Evaluation">
      <div class="dialog-copy">
        <h3>{{ selectedMember?.studentName }}</h3>
        <p>Advice is required before project completion.</p>
      </div>
      <el-form label-position="top">
        <el-form-item label="Advice" :class="{ 'is-error': evaluationError && !teacherEvaluationForm.teacherAdvice.trim() }">
          <el-input v-model="teacherEvaluationForm.teacherAdvice" type="textarea" :rows="5" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="Workflow Feedback">
          <el-radio-group v-model="teacherEvaluationForm.survey.workflow">
            <el-radio label="Smooth">Smooth</el-radio>
            <el-radio label="Acceptable">Acceptable</el-radio>
            <el-radio label="Needs improvement">Needs improvement</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="Suggestions">
          <el-input v-model="teacherEvaluationForm.survey.suggestions" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="teacherEvaluationDialog = false">Cancel</el-button>
        <el-button type="primary" :loading="submittingEvaluation" @click="submitTeacherEvaluation">Submit</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import ProjectOutcomePanel from '@/components/ProjectOutcomePanel.vue'
import api from '@/lib/api'

const route = useRoute()
const router = useRouter()
const activeTab = ref('members')
const loading = ref(false)
const workspaceProject = ref({})
const selectedMember = ref(null)
const terminationDialog = ref(false)
const terminationFeedback = ref('')
const submittingTermination = ref(false)
const teacherEvaluationDialog = ref(false)
const evaluationError = ref(false)
const submittingEvaluation = ref(false)
const uploadingPoster = ref(false)
const savingSummary = ref(false)
const surveyForm = reactive({
  handoverNotes: ''
})
const teacherEvaluationForm = reactive({
  teacherAdvice: '',
  survey: {
    workflow: '',
    suggestions: ''
  }
})

const projectCode = computed(() => String(route.params.projectCode || ''))
const project = computed(() => workspaceProject.value.project || {})
const closure = computed(() => workspaceProject.value.closure || {})
const teamMembers = computed(() => workspaceProject.value.teamMembers || [])
const posterState = computed(() => {
  if (closure.value.posterPublished) return 'Published'
  if (closure.value.posterPublishDecision === false) return 'Private'
  if (closure.value.posterUrl) return 'Uploaded'
  return 'Pending'
})

async function fetchProject() {
  loading.value = true
  try {
    const response = await api.get(`/flow/teacher/workspace/projects/${projectCode.value}`)
    workspaceProject.value = response.data?.data || {}
    surveyForm.handoverNotes = closure.value.teacherSurvey?.handoverNotes || ''
  } catch (error) {
    workspaceProject.value = {}
    ElMessage.error(error.response?.data?.message || 'Failed to load project workspace.')
  } finally {
    loading.value = false
  }
}

function statusClass(status = '') {
  return String(status || '').toLowerCase().replaceAll('_', '-')
}

function memberInitial(member) {
  return String(member.studentName || 'S').trim().slice(0, 1).toUpperCase()
}

async function uploadArtifact(artifactType, event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return
  const formData = new FormData()
  formData.append('artifactType', artifactType)
  formData.append('file', file)
  try {
    await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/artifacts`, formData)
    ElMessage.success('Artifact uploaded.')
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Artifact upload failed.')
  }
}

async function uploadPoster(file) {
  if (!file) return
  const formData = new FormData()
  formData.append('file', file)
  uploadingPoster.value = true
  try {
    await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/poster`, formData)
    ElMessage.success('Outcome poster uploaded.')
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Poster upload failed.')
  } finally {
    uploadingPoster.value = false
  }
}

async function saveProjectSummary(summary) {
  if (summary.length > 300) {
    ElMessage.warning('Project summary must be at most 300 characters.')
    return
  }
  savingSummary.value = true
  try {
    await api.put(`/flow/teacher/workspace/projects/${projectCode.value}/summary`, { summary })
    ElMessage.success('Project summary saved.')
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Project summary save failed.')
  } finally {
    savingSummary.value = false
  }
}

async function selectFinalArtifact(artifact) {
  try {
    await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/artifacts/${artifact.artifactId}/final`)
    ElMessage.success('Final artifact selected.')
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Final selection failed.')
  }
}

async function decidePoster(publish) {
  try {
    await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/poster-publication`, { publish })
    ElMessage.success('Poster decision saved.')
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Poster decision failed.')
  }
}

async function saveSurvey() {
  try {
    await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/closure-survey`, {
      survey: { handoverNotes: surveyForm.handoverNotes }
    })
    ElMessage.success('Closure survey saved.')
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Closure survey save failed.')
  }
}

async function openEvaluationStage() {
  try {
    await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/finalize`)
    ElMessage.success('Evaluation stage opened.')
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Cannot open evaluation stage.')
  }
}

function openTerminationDialog(member) {
  selectedMember.value = member
  terminationFeedback.value = ''
  terminationDialog.value = true
}

async function decideTermination(approved) {
  if (!approved && !terminationFeedback.value.trim()) {
    ElMessage.warning('Feedback is required when rejecting an exit request.')
    return
  }
  submittingTermination.value = true
  try {
    await api.post(`/flow/teacher/members/${selectedMember.value.memberId}/termination-decision`, {
      approved,
      feedback: approved ? 'Approved by supervisor.' : terminationFeedback.value.trim()
    })
    ElMessage.success(approved ? 'Exit approved.' : 'Exit rejected.')
    terminationDialog.value = false
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Exit decision failed.')
  } finally {
    submittingTermination.value = false
  }
}

function openTeacherEvaluation(member) {
  selectedMember.value = member
  teacherEvaluationForm.teacherAdvice = member.evaluation?.teacherAdvice || ''
  teacherEvaluationForm.survey.workflow = member.evaluation?.teacherSurvey?.workflow || ''
  teacherEvaluationForm.survey.suggestions = member.evaluation?.teacherSurvey?.suggestions || ''
  evaluationError.value = false
  teacherEvaluationDialog.value = true
}

async function submitTeacherEvaluation() {
  if (!teacherEvaluationForm.teacherAdvice.trim()) {
    evaluationError.value = true
    return
  }
  submittingEvaluation.value = true
  try {
    await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/members/${selectedMember.value.memberId}/evaluation`, {
      teacherAdvice: teacherEvaluationForm.teacherAdvice.trim(),
      survey: { ...teacherEvaluationForm.survey }
    })
    ElMessage.success('Teacher evaluation submitted.')
    teacherEvaluationDialog.value = false
    await fetchProject()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Teacher evaluation failed.')
  } finally {
    submittingEvaluation.value = false
  }
}

watch(projectCode, fetchProject)
onMounted(fetchProject)
</script>

<style scoped>
.project-workspace {
  --surface: #ffffff;
  --surface-soft: #fafafe;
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
  gap: 20px;
  color: var(--text);
}

.workspace-hero {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  gap: 14px;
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
.metric-card span,
.member-facts span,
.notice-box span,
.evaluation-box span {
  color: var(--coral);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0;
  text-transform: uppercase;
}

.workspace-hero h2,
.metric-card strong,
.member-card h3,
.panel h3,
.closure-task h3,
.dialog-copy h3 {
  margin: 0;
  color: var(--heading);
}

.workspace-hero h2 {
  font-size: 34px;
  line-height: 1.1;
  font-weight: 800;
}

.workspace-hero p,
.panel p,
.closure-task p,
.dialog-copy p,
.member-card p,
.notice-box p {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
}

.closure-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.metric-card,
.member-card,
.panel,
.state-card,
.closure-task,
.mini-empty,
.artifact-row {
  border: 1px solid var(--border);
  background: var(--surface);
  border-radius: 22px;
}

.metric-card {
  display: grid;
  gap: 10px;
  min-height: 112px;
  padding: 20px;
}

.metric-card strong {
  font-size: 24px;
  line-height: 1.15;
  overflow-wrap: anywhere;
}

.metric-card.tone-purple {
  background: var(--purple-soft);
}

.metric-card.tone-peach {
  background: #fff1ea;
}

.metric-card.tone-blue {
  background: var(--blue-soft);
}

.metric-card.tone-sage {
  background: var(--sage-soft);
}

.hub-tabs-wrapper {
  display: flex;
  justify-content: flex-start;
}

.hub-tabs {
  display: inline-flex;
  gap: 0;
  padding: 6px;
  border: 1px solid var(--border);
  border-radius: 999px;
  background: #ececf3;
}

.tab-btn {
  min-width: 150px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: #8c90a8;
  padding: 10px 22px;
  font: inherit;
  font-size: 15px;
  font-weight: 800;
  cursor: pointer;
  transition: color 0.22s ease, background 0.22s ease, box-shadow 0.22s ease, transform 0.16s ease;
}

.tab-btn:hover {
  color: var(--heading);
}

.tab-btn.active {
  background: #ffffff;
  color: var(--coral);
  box-shadow: 0 4px 12px rgba(36, 49, 104, 0.08);
}

.tab-content-area {
  display: grid;
  gap: 16px;
}

.member-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  gap: 16px;
}

.member-card {
  position: relative;
  overflow: hidden;
  display: grid;
  gap: 16px;
  min-height: 260px;
  padding: 20px;
  box-shadow: var(--shadow);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(252, 252, 255, 0.98)),
    repeating-linear-gradient(0deg, rgba(235, 235, 242, 0.62) 0 1px, transparent 1px 34px);
}

.member-card.warning {
  border-color: #ffd4d4;
  background:
    linear-gradient(180deg, #fff8f8 0%, #ffffff 100%),
    repeating-linear-gradient(0deg, rgba(255, 103, 103, 0.1) 0 1px, transparent 1px 34px);
}

.member-head,
.member-profile,
.member-facts,
.evaluation-box,
.panel-head,
.artifact-row,
.row-actions,
.action-row {
  display: flex;
  gap: 12px;
}

.member-head,
.panel-head,
.artifact-row {
  justify-content: space-between;
  align-items: flex-start;
}

.member-profile {
  align-items: center;
  min-width: 0;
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

.member-card h3 {
  font-size: 20px;
  line-height: 1.25;
}

.member-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.member-facts div,
.evaluation-box,
.notice-box {
  border: 1px solid var(--border);
  border-radius: 18px;
  padding: 14px;
  background: var(--surface-soft);
}

.member-facts strong,
.evaluation-box strong {
  display: block;
  margin-top: 6px;
  color: var(--heading);
  overflow-wrap: anywhere;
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

.status-pill.pending-termination {
  color: var(--warning);
  background: var(--warning-soft);
}

.status-pill.active {
  color: var(--sage);
  background: var(--sage-soft);
}

.notice-box {
  display: grid;
  gap: 12px;
  background: var(--coral-soft);
  border-color: #ffd4d4;
}

.evaluation-box {
  align-items: center;
  justify-content: space-between;
}

.closure-layout {
  display: grid;
  gap: 16px;
}

.panel {
  display: grid;
  gap: 18px;
  padding: 22px;
  box-shadow: var(--shadow);
}

.artifact-panel {
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(252, 252, 255, 0.98)),
    repeating-linear-gradient(90deg, rgba(74, 120, 255, 0.05) 0 1px, transparent 1px 28px);
}

.artifact-columns {
  display: grid;
  grid-template-columns: 1fr;
  gap: 16px;
}

.artifact-column {
  display: grid;
  gap: 10px;
}

.artifact-column h4 {
  margin: 0;
  color: var(--heading);
}

.artifact-row {
  align-items: center;
  padding: 13px;
  background: var(--surface);
}

.artifact-row.selected {
  border-color: #ffd4d4;
  background: var(--coral-soft);
}

.artifact-row div:first-child {
  min-width: 0;
  display: grid;
  gap: 4px;
}

.artifact-row strong {
  min-width: 0;
  color: var(--heading);
  overflow-wrap: anywhere;
}

.artifact-row span {
  color: var(--muted);
  font-size: 12px;
  font-weight: 800;
}

.closure-card-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  padding: 0;
  border: none;
  background: transparent;
  box-shadow: none;
}

.closure-task {
  display: grid;
  align-content: space-between;
  gap: 14px;
  min-height: 270px;
  padding: 20px;
  box-shadow: var(--shadow);
}

.poster-task {
  background: #fff8f8;
}

.survey-task {
  background: #ffffff;
}

.finalize-task {
  background: #eef4ff;
}

.survey-grid {
  display: grid;
  gap: 10px;
}

.row-actions,
.action-row {
  align-items: center;
  flex-wrap: wrap;
}

.row-actions a,
.link-button {
  color: var(--coral);
  border: none;
  background: transparent;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  text-decoration: none;
}

.primary-btn,
.secondary-btn,
.ghost-btn,
.icon-button {
  border: 1px solid transparent;
  border-radius: 12px;
  padding: 10px 16px;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: transform 0.18s ease, background 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}

.primary-btn:hover,
.secondary-btn:hover,
.ghost-btn:hover,
.icon-button:hover {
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

.ghost-btn {
  background: #f4f5fa;
  color: #68708f;
  border-color: var(--border);
}

.secondary-btn.disabled,
button:disabled,
.link-button:disabled {
  opacity: 0.52;
  cursor: not-allowed;
}

.mini-empty,
.state-card {
  padding: 22px;
  color: var(--muted);
  border-style: dashed;
  background: var(--surface);
}

.state-card {
  text-align: center;
}

.dialog-copy {
  display: grid;
  gap: 6px;
  margin-bottom: 16px;
}

.stamp-overlay {
  position: absolute;
  right: 18px;
  bottom: 16px;
  z-index: 0;
  pointer-events: none;
  opacity: 0.12;
  transform: rotate(-12deg);
}

.stamp-overlay span {
  display: block;
  border: 4px solid var(--sage);
  border-radius: 18px;
  padding: 9px 18px;
  color: var(--sage);
  font-size: 24px;
  font-weight: 900;
  text-transform: uppercase;
}

.stamp-overlay.small span {
  font-size: 20px;
}

.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.24s ease-out;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(12px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-12px);
}

@media (max-width: 1080px) {
  .closure-strip,
  .closure-card-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .workspace-hero,
  .panel-head,
  .member-head,
  .evaluation-box,
  .artifact-row {
    grid-template-columns: 1fr;
    display: grid;
  }

  .closure-strip,
  .artifact-columns,
  .closure-card-grid,
  .member-facts {
    grid-template-columns: 1fr;
  }

  .hub-tabs,
  .tab-btn {
    width: 100%;
  }

  .hub-tabs {
    display: grid;
  }
}
</style>
