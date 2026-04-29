<template>
  <section class="project-workspace workspace-project">
    <header class="workspace-hero project-hero">
      <button type="button" class="icon-button" aria-label="Back to teacher workspace" @click="router.push('/teacher/workspace')">
        <el-icon><ArrowLeft /></el-icon>
      </button>
      <div class="hero-copy">
        <span class="eyebrow">Project Workspace</span>
        <h2>{{ project.title || 'Project Workspace' }}</h2>
        <p>{{ project.projectCode }} · {{ project.currentMembers || 0 }} / {{ project.capacity || 0 }} members</p>
      </div>
      <button type="button" class="icon-button refresh-button" :disabled="loading" aria-label="Refresh project workspace" @click="fetchProject">
        <el-icon><Refresh /></el-icon>
      </button>
    </header>

    <div v-if="loading" class="empty-state state-panel">Loading project workspace...</div>

    <template v-else>
      <div class="closure-strip">
        <article class="metric-card" data-tone="project">
          <span>Closure</span>
          <strong>{{ closure.closureStatus || 'OPEN' }}</strong>
        </article>
        <article class="metric-card" data-tone="work">
          <span>Final Work</span>
          <strong>{{ closure.finalWork ? 'Selected' : 'Pending' }}</strong>
        </article>
        <article class="metric-card" data-tone="poster">
          <span>Poster</span>
          <strong>{{ posterState }}</strong>
        </article>
        <article class="metric-card" data-tone="complete">
          <span>Evaluation</span>
          <strong>{{ closure.studentEvaluationCompletedCount || 0 }} / {{ closure.activeMemberCount || 0 }}</strong>
        </article>
      </div>

      <el-tabs v-model="activeTab" class="workspace-tabs">
        <el-tab-pane label="Team Members" name="members">
          <div v-if="!teamMembers.length" class="empty-state">No members are currently attached to this project.</div>
          <div v-else class="member-grid">
            <article v-for="member in teamMembers" :key="member.memberId" class="member-card workspace-record" :class="{ warning: member.status === 'PENDING_TERMINATION' }">
              <div class="card-head">
                <div>
                  <h3>{{ member.studentName }}</h3>
                  <p>{{ member.studentNo || member.studentId }} · {{ member.major || member.department || 'No major set' }}</p>
                </div>
                <span class="status-pill" :class="statusClass(member.status)">
                  {{ member.status }}
                </span>
              </div>

              <div v-if="member.status === 'PENDING_TERMINATION'" class="notice-box">
                <strong>Exit Request</strong>
                <p>{{ member.terminationReason || 'No reason provided.' }}</p>
                <button type="button" class="primary-btn" :disabled="!member.canDecideTermination" @click="openTerminationDialog(member)">
                  Review Request
                </button>
              </div>

              <div v-if="closure.closureStatus === 'EVALUATION_OPEN'" class="evaluation-box">
                <div>
                  <strong>Teacher Evaluation</strong>
                  <p>{{ member.evaluation?.teacherEvaluated ? 'Submitted' : 'Required' }}</p>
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
        </el-tab-pane>

        <el-tab-pane label="Project Closure" name="closure">
          <div class="closure-layout">
            <section class="panel workspace-panel">
              <div class="panel-head">
                <div>
                  <h3>Artifacts</h3>
                  <p>Upload candidates and select final work or poster.</p>
                </div>
                <div class="action-row">
                  <label class="secondary-btn" :class="{ disabled: !closure.canUpload }">
                    Upload Work
                    <input type="file" hidden :disabled="!closure.canUpload" @change="uploadArtifact('WORK', $event)" />
                  </label>
                  <label class="secondary-btn" :class="{ disabled: !closure.canUpload }">
                    Upload Poster
                    <input type="file" hidden :disabled="!closure.canUpload" @change="uploadArtifact('POSTER', $event)" />
                  </label>
                </div>
              </div>

              <div class="artifact-columns">
                <div>
                  <h4>Work Files</h4>
                  <div v-if="!(closure.workArtifacts || []).length" class="mini-empty">No work files uploaded.</div>
                  <div v-for="artifact in closure.workArtifacts || []" :key="artifact.artifactId" class="artifact-row">
                    <div>
                      <strong>{{ artifact.originalFilename || artifact.fileUrl }}</strong>
                      <span>{{ artifact.status }}</span>
                    </div>
                    <div class="row-actions">
                      <a :href="artifact.fileUrl" target="_blank" rel="noreferrer">Open</a>
                      <button type="button" class="link-button" :disabled="artifact.finalArtifact || !closure.canUpload" @click="selectFinalArtifact(artifact)">
                        Select
                      </button>
                    </div>
                  </div>
                </div>

                <div>
                  <h4>Poster Files</h4>
                  <div v-if="!(closure.posterArtifacts || []).length" class="mini-empty">No poster files uploaded.</div>
                  <div v-for="artifact in closure.posterArtifacts || []" :key="artifact.artifactId" class="artifact-row">
                    <div>
                      <strong>{{ artifact.originalFilename || artifact.fileUrl }}</strong>
                      <span>{{ artifact.status }}</span>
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

            <section class="panel workspace-panel">
              <div class="panel-head">
                <div>
                  <h3>Poster Publication</h3>
                  <p>{{ posterState }}</p>
                </div>
                <div class="action-row">
                  <button type="button" class="secondary-btn" :disabled="!closure.canUpload || !closure.finalPoster" @click="decidePoster(true)">
                    Publish
                  </button>
                  <button type="button" class="secondary-btn" :disabled="!closure.canUpload" @click="decidePoster(false)">
                    No Poster
                  </button>
                </div>
              </div>
            </section>

            <section class="panel workspace-panel">
              <div class="panel-head">
                <div>
                  <h3>Closure Survey</h3>
                  <p>Optional teacher notes for project closure.</p>
                </div>
                <button type="button" class="secondary-btn" :disabled="closure.closureStatus === 'COMPLETED'" @click="saveSurvey">
                  Save Survey
                </button>
              </div>
              <div class="survey-grid">
                <el-input v-model="surveyForm.outcomeSummary" type="textarea" :rows="3" placeholder="Outcome summary" />
                <el-input v-model="surveyForm.handoverNotes" type="textarea" :rows="3" placeholder="Handover notes" />
              </div>
            </section>

            <section class="panel workspace-panel finalize-panel">
              <div>
                <h3>Open Evaluation Stage</h3>
                <p>Locks closure prerequisites and asks active members to complete final evaluation.</p>
              </div>
              <button type="button" class="primary-btn" :disabled="!closure.canOpenEvaluation" @click="openEvaluationStage">
                Open Evaluation
              </button>
            </section>
          </div>
        </el-tab-pane>
      </el-tabs>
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
        <el-button type="danger" plain :loading="submittingTermination" @click="decideTermination(false)">Reject</el-button>
        <el-button type="primary" :loading="submittingTermination" @click="decideTermination(true)">Approve</el-button>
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
const surveyForm = reactive({
  outcomeSummary: '',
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
  if (closure.value.posterPublishDecision === false) return 'No publication'
  if (closure.value.finalPoster) return 'Selected'
  return 'Pending'
})

async function fetchProject() {
  loading.value = true
  try {
    const response = await api.get(`/flow/teacher/workspace/projects/${projectCode.value}`)
    workspaceProject.value = response.data?.data || {}
    surveyForm.outcomeSummary = closure.value.teacherSurvey?.outcomeSummary || ''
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
      survey: { ...surveyForm }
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
  --surface: #fffdf9;
  --surface-soft: #f8f1e8;
  --surface-quiet: #fcf8f2;
  --border: #e6dac9;
  --border-strong: #d7c6b1;
  --text: #19243e;
  --muted: #70766f;
  --soft-text: #9a8876;
  --primary: #263f66;
  --primary-hover: #1f3456;
  --accent: #d75d43;
  --success: #2f7d62;
  --warning: #a66715;
  --danger: #b53a32;
  --shadow: 0 16px 34px rgba(64, 46, 31, 0.08);
  display: grid;
  gap: 16px;
  color: var(--text);
}

.workspace-hero {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  gap: 14px;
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

.eyebrow {
  color: var(--accent);
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0;
  text-transform: uppercase;
}

.workspace-hero h2,
.metric-card strong,
.member-card h3,
.panel h3,
.panel h4,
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
.panel p,
.dialog-copy p,
.member-card p {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
}

.closure-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.metric-card,
.member-card,
.panel,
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

.metric-card[data-tone="work"]::before {
  background: var(--accent);
}

.metric-card[data-tone="poster"]::before {
  background: var(--warning);
}

.metric-card[data-tone="complete"]::before {
  background: var(--success);
}

.metric-card strong {
  font-size: 22px;
  line-height: 1.15;
}

.metric-card span,
.artifact-row span {
  color: var(--muted);
  font-size: 12px;
  font-weight: 700;
}

.metric-card span {
  color: var(--soft-text);
  font-weight: 900;
  text-transform: uppercase;
}

.workspace-tabs {
  background: transparent;
}

:deep(.workspace-tabs .el-tabs__header) {
  margin: 0 0 14px;
  border-bottom: 1px solid var(--border);
}

:deep(.workspace-tabs .el-tabs__nav-wrap::after) {
  display: none;
}

:deep(.workspace-tabs .el-tabs__item) {
  color: var(--muted);
  font-weight: 800;
}

:deep(.workspace-tabs .el-tabs__item.is-active) {
  color: var(--accent);
}

:deep(.workspace-tabs .el-tabs__active-bar) {
  background: var(--accent);
}

.member-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 12px;
}

.member-card {
  padding: 16px;
  display: grid;
  gap: 14px;
  box-shadow: var(--shadow);
}

.workspace-record {
  background:
    linear-gradient(180deg, rgba(255, 253, 249, 0.98), rgba(252, 248, 242, 0.98)),
    repeating-linear-gradient(0deg, rgba(215, 198, 177, 0.18) 0 1px, transparent 1px 34px);
}

.member-card.warning {
  border-color: #e8c98d;
  background:
    linear-gradient(180deg, rgba(255, 250, 242, 0.98), rgba(255, 247, 235, 0.98)),
    repeating-linear-gradient(0deg, rgba(166, 103, 21, 0.12) 0 1px, transparent 1px 34px);
}

.card-head,
.panel-head,
.artifact-row,
.evaluation-box,
.finalize-panel {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.member-card h3 {
  font-size: 18px;
}

.status-pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: #e9eef6;
  color: var(--primary);
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

.status-pill.pending-termination {
  background: #fff3df;
  color: var(--warning);
}

.status-pill.active {
  background: #e7f5ef;
  color: var(--success);
}

.notice-box,
.evaluation-box {
  background: rgba(248, 241, 232, 0.76);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 12px;
}

.notice-box p {
  margin-bottom: 12px;
}

.closure-layout {
  display: grid;
  gap: 12px;
}

.panel {
  padding: 18px;
  display: grid;
  gap: 14px;
  box-shadow: var(--shadow);
}

.workspace-panel {
  background:
    linear-gradient(180deg, rgba(255, 253, 249, 0.98), rgba(252, 248, 242, 0.98)),
    repeating-linear-gradient(90deg, rgba(38, 63, 102, 0.035) 0 1px, transparent 1px 28px);
}

.artifact-columns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.artifact-columns > div {
  display: grid;
  gap: 8px;
}

.artifact-row {
  align-items: center;
  padding: 11px;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: rgba(255, 253, 249, 0.78);
}

.artifact-row div:first-child {
  min-width: 0;
  display: grid;
  gap: 3px;
}

.artifact-row strong {
  min-width: 0;
  overflow-wrap: anywhere;
}

.row-actions,
.action-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.row-actions a,
.link-button {
  color: var(--accent);
  border: none;
  background: transparent;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  text-decoration: none;
}

.primary-btn,
.secondary-btn,
.icon-button {
  border-radius: 8px;
  padding: 9px 13px;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  border: 1px solid transparent;
  transition: transform 0.16s ease, background 0.16s ease, border-color 0.16s ease, box-shadow 0.16s ease;
}

.primary-btn:hover,
.secondary-btn:hover,
.icon-button:hover {
  transform: translateY(-1px);
}

.primary-btn {
  background: var(--primary);
  color: white;
  box-shadow: 0 10px 20px rgba(38, 63, 102, 0.16);
}

.primary-btn:hover {
  background: var(--primary-hover);
}

.secondary-btn,
.icon-button {
  background: var(--surface-soft);
  color: var(--primary);
  border-color: var(--border);
}

.secondary-btn.disabled,
button:disabled,
.link-button:disabled {
  opacity: 0.52;
  cursor: not-allowed;
}

.survey-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.mini-empty,
.empty-state {
  color: var(--muted);
}

.mini-empty {
  padding: 10px;
  border: 1px dashed var(--border);
  border-radius: 8px;
  background: rgba(255, 253, 249, 0.6);
}

.empty-state {
  padding: 22px;
  text-align: center;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
}

.state-panel {
  border-style: dashed;
  background: rgba(255, 253, 249, 0.82);
}

@media (max-width: 900px) {
  .closure-strip,
  .artifact-columns,
  .survey-grid {
    grid-template-columns: 1fr;
  }

  .workspace-hero,
  .card-head,
  .panel-head,
  .finalize-panel {
    grid-template-columns: 1fr;
    display: grid;
  }

  .workspace-hero {
    padding: 18px;
  }
}
</style>
