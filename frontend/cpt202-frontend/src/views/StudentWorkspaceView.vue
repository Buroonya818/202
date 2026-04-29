<template>
  <section class="workspace-container">
    <section class="page-title">
      <h2>My Workspace</h2>
      <p>Manage your enrolled projects, process termination requests, and complete post-project evaluations.</p>
    </section>

    <!-- Workspace Tabs -->
    <div class="hub-tabs-wrapper">
      <div class="hub-tabs">
        <button class="tab-btn" :class="{ active: viewMode === 'active' }" @click="viewMode = 'active'">
          Active Projects
        </button>
        <button class="tab-btn" :class="{ active: viewMode === 'archived' }" @click="viewMode = 'archived'">
          Archived Projects
        </button>
      </div>
    </div>

    <!-- Active Projects List -->
    <transition name="fade-slide" mode="out-in">
      <div v-if="viewMode === 'active'" key="active" class="project-grid">
        <div v-if="loading" class="empty-state">Loading workspace...</div>
        <div v-else-if="!activeProjects.length" class="empty-state">No accepted project is currently attached to your workspace.</div>
        <div v-for="project in activeProjects" :key="project.memberId || project.id" class="project-card">
          <!-- Pending Overlay -->
          <div v-if="project.memberStatus === 'PENDING_TERMINATION'" class="pending-overlay">
            <el-icon class="pending-icon"><Lock /></el-icon>
            <span class="pending-text">Awaiting Supervisor Approval</span>
          </div>

          <div class="card-header">
            <h4>{{ project.title }}</h4>
            <span class="status-badge" :class="statusClass(project.memberStatus)">
              {{ statusText(project.memberStatus) }}
            </span>
          </div>
          <p class="teacher-name">Supervisor: {{ project.teacherName || project.teacher }}</p>
          
          <div v-if="project.teacherFeedback" class="alert-box error">
            <strong>Supervisor Feedback:</strong>
            <p>{{ project.teacherFeedback }}</p>
          </div>

          <div class="card-body">
            <p>{{ project.description }}</p>
          </div>

          <div class="card-actions">
            <button class="primary-btn" @click="router.push(`/student/projects/${project.projectCode || project.id}`)">Project Details</button>
            <button 
              v-if="canRequestTermination(project)" 
              class="ghost-btn danger" 
              @click="openTerminationDialog(project)"
            >
              Request Termination
            </button>
          </div>
        </div>
      </div>

      <!-- Archived Projects List -->
      <div v-else-if="viewMode === 'archived'" key="archived" class="project-grid">
        <div v-if="!archivedProjects.length" class="empty-state">No archived project record is available yet.</div>
        <div v-for="project in archivedProjects" :key="project.id" class="project-card">
          
          <!-- Successfully Completed Watermark -->
          <div v-if="project.isEvaluated" class="watermark-overlay">
            <span class="watermark-text">✅ Evaluation Completed</span>
          </div>

          <div class="card-header">
            <h4>{{ project.title }}</h4>
            <span class="status-badge closed">CLOSED</span>
          </div>
          <p class="teacher-name">Supervisor: {{ project.teacher }}</p>

          <div class="card-actions">
            <button class="primary-btn" @click="openEvaluationDialog(project)">
              {{ project.isEvaluated ? 'View Evaluation & Feedback' : 'Complete Evaluation' }}
            </button>
          </div>
        </div>
      </div>
    </transition>

    <!-- PBI 3: Termination Request Dialog -->
    <el-dialog v-model="terminatingDialog" width="500px" title="Request Project Termination">
      <div class="dialog-copy">
        <h3>{{ selectedProject?.title }}</h3>
        <p class="muted">Please provide a valid reason for termination. This will be sent to your supervisor for review.</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="Reason for Termination (Required)" :class="{ 'is-error': terminationError }">
          <el-input 
            v-model="terminationReason" 
            type="textarea" 
            :rows="5" 
            placeholder="E.g., Time conflicts, medical reasons, or mismatched research interests..." 
            @input="terminationError = false"
          />
          <div v-if="terminationError" class="error-msg">A valid reason must be provided to submit a termination request.</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="terminatingDialog = false">Cancel</el-button>
        <el-button type="danger" :loading="submittingTermination" @click="submitTermination">Submit Request</el-button>
      </template>
    </el-dialog>

    <!-- PBI 4: Mutual Evaluation Full-screen Dialog -->
    <el-dialog v-model="evaluationDialog" width="70%" title="Post-Project Evaluation" destroy-on-close align-center>
      <div class="dialog-copy">
        <h3>{{ selectedProject?.title }}</h3>
        <p class="muted">{{ selectedProject?.isEvaluated ? 'Evaluation record is locked and archived.' : 'Once submitted, this evaluation cannot be modified. Your feedback helps improve future academic experiences.' }}</p>
      </div>

      <div class="eval-layout">
        <!-- Teacher Advice Readonly Display if Evaluated -->
        <div v-if="selectedProject?.isEvaluated && selectedProject?.teacherAdvice" class="teacher-advice-box">
          <div class="advice-header">
            <span class="advice-label">Supervisor Feedback</span>
          </div>
          <p class="advice-text">"{{ selectedProject.teacherAdvice }}"</p>
        </div>

        <el-form label-position="top" :disabled="selectedProject?.isEvaluated">
          <!-- Core Rating -->
          <div class="form-section">
            <h4>Core Evaluation (Required)</h4>
            <el-form-item label="Overall Satisfaction Rating" required>
              <el-rate v-model="evalForm.rating" />
            </el-form-item>
            <el-form-item label="Qualitative Review of Supervisor & Project Experience" required :class="{ 'is-error': evalError }">
              <el-input 
                v-model="evalForm.review" 
                type="textarea" 
                :rows="4" 
                placeholder="How was your experience working on this project?" 
                maxlength="2000"
                show-word-limit
                @input="evalError = false"
              />
              <div v-if="evalError" class="error-msg">A qualitative review must be provided before submission.</div>
            </el-form-item>
          </div>

          <el-divider />

          <!-- Optional Survey JSON -->
          <div class="form-section optional-survey-box">
            <h4>System Feedback Survey (Optional)</h4>
            <el-form-item label="1. How would you rate the pairing and allocation process?">
              <el-radio-group v-model="evalForm.survey.sys_usability">
                <el-radio label="Very Good">Very Smooth</el-radio>
                <el-radio label="Good">Acceptable</el-radio>
                <el-radio label="Bad">Needs Improvement</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="2. Do you have any suggestions for the system?">
              <el-input v-model="evalForm.survey.suggestions" type="text" placeholder="Your suggestions..." />
            </el-form-item>
          </div>
        </el-form>
      </div>

      <template #footer>
        <el-button @click="evaluationDialog = false">{{ selectedProject?.isEvaluated ? 'Close Record' : 'Cancel' }}</el-button>
        <el-button v-if="!selectedProject?.isEvaluated" type="primary" @click="submitEvaluation">Submit Archival Entry</el-button>
      </template>
    </el-dialog>

  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const router = useRouter()
const viewMode = ref('active')

const loading = ref(false)
const workspace = ref({})
const activeProjects = computed(() => workspace.value.activeProjects || [])
const archivedProjects = computed(() => workspace.value.archivedProjects || [])
const policy = computed(() => workspace.value.policy || {})


// --- PBI 3: Termination Logic ---
const terminatingDialog = ref(false)
const selectedProject = ref(null)
const terminationReason = ref('')
const terminationError = ref(false)
const submittingTermination = ref(false)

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
  return String(status || 'ACTIVE').toLowerCase()
}

function statusText(status) {
  if (status === 'PENDING_TERMINATION') return 'PENDING TERMINATION'
  return status || 'ACTIVE'
}

function canRequestTermination(project) {
  return project?.memberStatus === 'ACTIVE'
    && project?.canRequestTermination
    && !policy.value.secondRoundEnabled
}

function openTerminationDialog(project) {
  selectedProject.value = project
  terminationReason.value = ''
  terminationError.value = false
  terminatingDialog.value = true
}

async function submitTermination() {
  if (!terminationReason.value.trim()) {
    terminationError.value = true
    return
  }
  if (!selectedProject.value?.memberId) return

  submittingTermination.value = true
  try {
    const response = await api.post(`/flow/student/members/${selectedProject.value.memberId}/termination-request`, {
      reason: terminationReason.value
    })
    ElMessage.success(response.data?.message || 'Termination request submitted. Waiting for supervisor approval.')
    terminatingDialog.value = false
    await fetchWorkspace()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Termination request failed.')
  } finally {
    submittingTermination.value = false
  }
}


// --- PBI 4: Evaluation Logic (Backend Integration Ready) ---
/*
 * FRONTEND-BACKEND INTEGRATION NOTES (PBI 4):
 * API Endpoint: POST /api/student/projects/{projectId}/evaluation
 * Request Body: {
 *   rating: number (1-5),
 *   review: string (Max Length 2000),
 *   surveyData: jsonb (Optional Map for survey questions)
 * }
 * Expected Backend Action: Create corresponding Evaluation entity mapped to ProjectMember.
 */
const evaluationDialog = ref(false)
const evalError = ref(false)
const evalForm = reactive({
  rating: 0,
  review: '',
  survey: {
    sys_usability: '',
    suggestions: ''
  }
})

function openEvaluationDialog(project) {
  selectedProject.value = project
  if (!project.isEvaluated) {
    evalForm.rating = 0
    evalForm.review = ''
    evalForm.survey.sys_usability = ''
    evalForm.survey.suggestions = ''
  } else {
    // TODO: Replace with real api.get() call targeting /api/student/evaluations/{projectId}
    evalForm.rating = 5
    evalForm.review = 'The supervisor provided excellent guidance throughout the project.'
    evalForm.survey.sys_usability = 'Very Good'
    evalForm.survey.suggestions = 'No suggestions, works great.'
  }
  evalError.value = false
  evaluationDialog.value = true
}

async function submitEvaluation() {
  if (!evalForm.rating || !evalForm.review.trim()) {
    evalError.value = true
    ElMessage.warning('Required fields cannot be empty.')
    return
  }

  // TODO: Replace with real api.post() call
  console.log('[PBI4] Evaluation Submitting: ', evalForm)
  selectedProject.value.isEvaluated = true
  ElMessage.success('Evaluation successfully archived.')
  evaluationDialog.value = false
}

onMounted(fetchWorkspace)
</script>

<style scoped>
.workspace-container {
  display: flex;
  flex-direction: column;
}

.page-title { margin-bottom: 24px; }
.page-title h2 { font-size: 28px; font-weight: 800; color: #111111; margin: 0 0 8px; }
.page-title p { color: #6c7293; margin: 0; font-size: 14px; }

/* HUB TABS STYLE */
.hub-tabs-wrapper { display: flex; justify-content: flex-start; margin-bottom: 30px; }
.hub-tabs { display: inline-flex; background-color: #ececf3; border-radius: 9999px; padding: 6px; }
.tab-btn { border: none; background: transparent; padding: 10px 24px; border-radius: 9999px; font-size: 15px; font-weight: 700; color: #8c90a8; cursor: pointer; transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1); }
.tab-btn:hover { color: #28305f; }
.tab-btn.active { background-color: #ffffff; color: #111827; box-shadow: 0 4px 12px rgba(0,0,0,0.06); }

/* CARDS */
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 24px; }
.empty-state { grid-column: 1 / -1; border: 1px dashed #d8dbe8; border-radius: 12px; padding: 24px; color: #6c7293; background: #fff; text-align: center; }
.project-card { position: relative; background: white; border-radius: 20px; padding: 24px; box-shadow: 0 4px 16px rgba(0,0,0,0.03); display: flex; flex-direction: column; overflow: hidden; }
.card-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 8px; }
.card-header h4 { font-size: 18px; color: #1f2452; margin: 0; font-weight: 700; }
.status-badge { font-size: 11px; padding: 4px 10px; border-radius: 999px; font-weight: 700; }
.status-badge.active { background: #e3ffe5; color: #1fb922; }
.status-badge.pending_termination { background: #ffe9d9; color: #ff8c3a; }
.status-badge.closed { background: #e6e9f2; color: #5a6485; }

.teacher-name { color: #9299b8; font-size: 13px; font-weight: 600; margin: 0 0 16px 0; }
.card-body { color: #555b7a; font-size: 14px; line-height: 1.6; flex: 1; margin-bottom: 24px; }

/* ACTIONS */
.card-actions { display: flex; gap: 12px; margin-top: auto; justify-content: flex-end;}
.primary-btn { background: #1f2452; color: white; border: none; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; }
.ghost-btn.danger { background: transparent; color: #ff4757; border: 1px solid #ff4757; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; }

/* OVERLAYS */
.pending-overlay { position: absolute; top: 0; left: 0; right: 0; bottom: 0; background: rgba(255,255,255, 0.85); backdrop-filter: blur(4px); z-index: 10; display: flex; flex-direction: column; justify-content: center; align-items: center; color: #ff8c3a; gap: 12px; }
.pending-icon { font-size: 40px; }
.pending-text { font-weight: 800; font-size: 15px; }

.watermark-overlay { position: absolute; top: 0; left: 0; right: 0; bottom: 0; z-index: 0; pointer-events: none; display: flex; justify-content: center; align-items: center; opacity: 0.12; transform: rotate(-15deg); }
.watermark-text { font-size: 34px; font-weight: 900; color: #2ed573; border: 4px solid #2ed573; padding: 10px 20px; border-radius: 16px; text-transform: uppercase; }

/* EVAL FORM */
.eval-layout { display: flex; flex-direction: column; gap: 24px; }
.form-section { background: #f9f9fc; padding: 24px; border-radius: 16px; }
.form-section h4 { margin-top: 0; color: #111; font-weight: 800;}
.optional-survey-box { background: #fdfdfd; border: 1px dashed #ddd; }

/* Teacher Advice Inside Modal */
.teacher-advice-box { background: #fffcf8; border: 1px solid #f6e6d5; padding: 20px; border-radius: 16px; box-shadow: 0 4px 12px rgba(211,140,75, 0.05); }
.advice-header { margin-bottom: 8px; }
.advice-label { font-size: 14px; font-weight: 800; color: #d38c4b; }
.advice-text { margin: 0; font-size: 16px; font-weight: 600; color: #5f4a38; line-height: 1.6; font-style: italic; }

.error-msg { color: #ff4757; font-size: 12px; margin-top: 4px; }
.alert-box.error { background-color: #ffeef0; color: #ff4757; padding: 12px 16px; border-radius: 12px; margin-bottom: 16px; border-left: 4px solid #ff4757; }

/* Trans */
.fade-slide-enter-active, .fade-slide-leave-active { transition: all 0.3s ease; }
.fade-slide-enter-from { opacity: 0; transform: translateY(10px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-10px); }
</style>
