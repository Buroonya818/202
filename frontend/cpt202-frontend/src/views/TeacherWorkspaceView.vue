<template>
  <section class="teacher-workspace">
    <section class="page-title">
      <h2>Team Management & Follow-ups</h2>
      <p>Manage your active project members, review termination requests, and complete post-project evaluations.</p>
    </section>

    <!-- Workspace Tabs -->
    <div class="hub-tabs-wrapper">
      <div class="hub-tabs">
        <button class="tab-btn" :class="{ active: viewMode === 'active' }" @click="viewMode = 'active'">
          Active Members (Roster)
        </button>
        <button class="tab-btn" :class="{ active: viewMode === 'archived' }" @click="viewMode = 'archived'">
          Archived & Evaluations
        </button>
      </div>
    </div>

    <transition name="fade-slide" mode="out-in">
      <!-- Active Member List -->
      <div v-if="viewMode === 'active'" key="active" class="project-grid roster-grid">
        <div 
          v-for="member in activeMembers" 
          :key="member.id" 
          class="project-card"
          :class="{'warning-card': member.status === 'PENDING_TERMINATION'}"
        >
          <div class="card-header">
            <h4>{{ member.studentName }}</h4>
            <span class="status-badge" :class="member.status.toLowerCase()">
              {{ member.status === 'PENDING_TERMINATION' ? 'PENDING TERMINATION' : 'ACTIVE' }}
            </span>
          </div>
          <p class="teacher-name">Project: {{ member.projectTitle }}</p>
          
          <div class="card-body">
            <p><strong>Student ID:</strong> {{ member.studentId }}</p>
            <p v-if="member.status === 'ACTIVE'" class="muted-info">
              This member is actively participating in the project. No immediate actions required.
            </p>
            <p v-if="member.status === 'PENDING_TERMINATION'" class="alert-text">
              <strong>Action Required:</strong> The student has submitted a termination request. Please review and respond to prevent process blockers.
            </p>
          </div>

          <div class="card-actions" :class="{'center-action': member.status === 'PENDING_TERMINATION'}">
            <!-- Normal state actions -->
            <button v-if="member.status === 'ACTIVE'" class="secondary-btn">View Profile</button>
            <button v-if="member.status === 'ACTIVE'" class="secondary-btn">Project Workspace</button>

            <!-- Pending termination actions -->
            <template v-if="member.status === 'PENDING_TERMINATION'">
              <button class="primary-btn danger-pulse" @click="openTerminationDetail(member)">Review Request</button>
            </template>
          </div>
        </div>
      </div>

      <!-- Closed Member List -->
      <div v-else-if="viewMode === 'archived'" key="archived" class="project-grid">
        <div v-for="member in archivedMembers" :key="member.id" class="project-card">
          
          <div v-if="member.isEvaluated" class="watermark-overlay">
            <span class="watermark-text">✅ Completed</span>
          </div>

          <div class="card-header">
            <h4>{{ member.studentName }}</h4>
            <span class="status-badge closed">CLOSED</span>
          </div>
          <p class="teacher-name">Project: {{ member.projectTitle }}</p>

          <div class="card-actions center-action">
            <button class="primary-btn" @click="openEvaluationDialog(member)">
              {{ member.isEvaluated ? 'View Submitted Evaluation' : 'Complete Evaluation (Required)' }}
            </button>
          </div>
        </div>
      </div>
    </transition>

    <!-- Handle Termination Review Dialog -->
    <el-dialog v-model="terminationDetailDialog" width="600px" title="Review Termination Request">
      <div class="dialog-copy">
        <h3>Request from {{ selectedMember?.studentName }}</h3>
        <p class="muted">Review the student's reasoning for terminating the project involvement.</p>
      </div>
      
      <div class="reason-paper">
        <strong>"</strong>{{ selectedMember?.terminationReason }}<strong>"</strong>
      </div>

      <template #footer>
        <el-button type="danger" plain @click="openRejectDialog(selectedMember)">Reject (Retain Member)</el-button>
        <el-button type="primary" @click="approveTermination(selectedMember)">Approve (Release Slot)</el-button>
      </template>
    </el-dialog>


    <!-- Reject Termination Dialog -->
    <el-dialog v-model="rejectDialogVisible" width="500px" title="Reject Termination Request" align-center>
      <div class="dialog-copy">
        <h3 style="color: #ff4757;">Rejecting {{ selectedMember?.studentName }}</h3>
        <p class="muted">You must provide a clear reason for denying the termination request. This feedback will be sent to the student.</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="Rejection Justification (Required)" :class="{ 'is-error': rejectError }">
          <el-input 
            v-model="rejectReason" 
            type="textarea" 
            :rows="4" 
            placeholder="Please specify why the request is denied..." 
            @input="rejectError = false"
          />
          <div v-if="rejectError" class="error-msg">A justification must be provided to reject the request.</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="rejectDialogVisible = false">Cancel</el-button>
        <el-button type="danger" @click="submitReject">Confirm Rejection</el-button>
      </template>
    </el-dialog>

    <!-- Final Evaluation Dialog -->
    <el-dialog v-model="evalDialogVisible" width="70%" title="Post-Project Supervisor Evaluation" destroy-on-close align-center>
      <div class="dialog-copy">
        <h3>Evaluation for {{ selectedMember?.studentName }}</h3>
        <p class="muted">{{ selectedMember?.isEvaluated ? 'This evaluation is archived and read-only.' : 'The evaluation provides closure for the student and helps improve the pairing system. Submitted evaluations cannot be amended.' }}</p>
      </div>

      <div class="eval-layout">
        <el-form label-position="top" :disabled="selectedMember?.isEvaluated">
          
          <!-- Core Advice -->
          <div class="form-section">
            <h4>Academic & Collaborative Feedback (Visible to Student)</h4>
            <el-form-item label="Provide a qualitative review or constructive advice regarding the student's performance:" :class="{ 'is-error': evalError }">
              <el-input 
                v-model="evalForm.advice" 
                type="textarea" 
                :rows="6" 
                placeholder="Detail the student's contributions, strengths, and areas for improvement..." 
                maxlength="2000"
                show-word-limit
                @input="evalError = false"
              />
              <div v-if="evalError" class="error-msg">Qualitative feedback is mandatory for the final archival entry.</div>
            </el-form-item>
          </div>

          <el-divider />

          <!-- Optional Teacher Survey -->
          <div class="form-section optional-survey-box">
            <h4>System Usability Survey (Visible to Admin Only)</h4>
            <el-form-item label="1. How would you rate the pairing and termination management workflow?">
              <el-radio-group v-model="evalForm.survey.sys_efficiency">
                <el-radio label="Very Good">Highly Efficient</el-radio>
                <el-radio label="Good">Acceptable</el-radio>
                <el-radio label="Bad">Needs Improvement</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="2. Do you have any system recommendations for the administrators?">
              <el-input v-model="evalForm.survey.suggestions" type="text" placeholder="Recommendations..." />
            </el-form-item>
          </div>
        </el-form>
      </div>

      <template #footer>
        <el-button @click="evalDialogVisible = false">{{ selectedMember?.isEvaluated ? 'Close Record' : 'Cancel' }}</el-button>
        <el-button v-if="!selectedMember?.isEvaluated" type="primary" @click="submitEvaluation">Submit Archival Entry</el-button>
      </template>
    </el-dialog>

  </section>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

const viewMode = ref('active')

// --- Mock Data ---
const activeMembers = ref([
  {
    id: 1,
    studentName: 'Alice Johnson',
    studentId: '1902030',
    projectTitle: 'LLM Natural Language Interaction Architecture',
    status: 'ACTIVE',
    terminationReason: ''
  },
  {
    id: 2,
    studentName: 'Bob Smith',
    studentId: '2019343',
    projectTitle: 'LLM Natural Language Interaction Architecture',
    status: 'PENDING_TERMINATION',
    terminationReason: 'Hello Professor, due to an unexpected transfer to another faculty next semester, I will not be able to attend the lab sessions or contribute to the project realistically. I sincerely apologize for the inconvenience and request your approval for termination.'
  },
  {
    id: 5,
    studentName: 'Charlie Davis',
    studentId: '2209121',
    projectTitle: 'Cloud Native Big Data Platform',
    status: 'ACTIVE',
    terminationReason: ''
  }
])

const archivedMembers = ref([
  {
    id: 3,
    studentName: 'Diana Prince',
    studentId: '1802931',
    projectTitle: 'Distributed Cloud Storage System',
    isEvaluated: false,
    teacherAdvice: ''
  },
  {
    id: 4,
    studentName: 'Evan Wright',
    studentId: '1839211',
    projectTitle: 'Distributed Cloud Storage System',
    isEvaluated: true,
    teacherAdvice: 'Evan demonstrated excellent engineering skills and strong teamwork. I highly recommend him for future advanced roles.'
  }
])
// --- End Mock Data ---

// --- Logic: Terminations (Backend Integration Ready) ---
/*
 * FRONTEND-BACKEND INTEGRATION NOTES (PBI 3 - Supervisor side):
 * Approve Endpoint: POST /api/teacher/projects/members/{memberId}/approve-termination
 * Expected Action: Changes member status to TERMINATED, frees up 1 project capacity.
 * 
 * Reject Endpoint: POST /api/teacher/projects/members/{memberId}/reject-termination
 * Request Body: { feedback: string (Max Length 500) }
 * Expected Action: Reverts member status to ACTIVE, saves feedback for student visibility.
 */
const terminationDetailDialog = ref(false)
const selectedMember = ref(null)

function openTerminationDetail(member) {
  selectedMember.value = member
  terminationDetailDialog.value = true
}

async function approveTermination(member) {
  ElMessageBox.confirm(
    'Approving this termination will release 1 capacity slot for the project. This action cannot be undone. Proceed?',
    'Confirmation',
    { confirmButtonText: 'Approve', cancelButtonText: 'Cancel', type: 'warning' }
  ).then(() => {
    // TODO: Replace with api.post() to approve endpoint
    activeMembers.value = activeMembers.value.filter(m => m.id !== member.id)
    terminationDetailDialog.value = false
    ElMessage.success('Termination approved. Project capacity threshold updated.')
  }).catch(() => {})
}

// --- Logic: Reject Termination ---
const rejectDialogVisible = ref(false)
const rejectReason = ref('')
const rejectError = ref(false)

function openRejectDialog(member) {
  rejectReason.value = ''
  rejectError.value = false
  rejectDialogVisible.value = true
}

async function submitReject() {
  if (!rejectReason.value.trim()) {
    rejectError.value = true
    return
  }
  // TODO: Replace with api.post() to reject endpoint
  selectedMember.value.status = 'ACTIVE'
  ElMessage.success('Termination rejected. The feedback has been dispatched to the student.')
  rejectDialogVisible.value = false
  terminationDetailDialog.value = false
}

// --- Logic: Evaluation (Backend Integration Ready) ---
/*
 * FRONTEND-BACKEND INTEGRATION NOTES (PBI 4 - Supervisor side):
 * Submit Endpoint: POST /api/teacher/projects/members/{memberId}/evaluation
 * Request Body: {
 *   teacherAdvice: string (Max Length 2000),
 *   surveyData: jsonb (Optional map of admin survey answers)
 * }
 * Expected Action: Marks the mapping as evaluated on the teacher side. Updates ProjectMember or Evaluation tables.
 */
const evalDialogVisible = ref(false)
const evalError = ref(false)
const evalForm = reactive({
  advice: '',
  survey: {
    sys_efficiency: '',
    suggestions: ''
  }
})

function openEvaluationDialog(member) {
  selectedMember.value = member
  if (!member.isEvaluated) {
    evalForm.advice = ''
    evalForm.survey.sys_efficiency = ''
    evalForm.survey.suggestions = ''
  } else {
    // TODO: Replace with api.get() to fetch existing evaluation
    evalForm.advice = member.teacherAdvice
    evalForm.survey.sys_efficiency = 'Very Good'
    evalForm.survey.suggestions = 'The UI is much cleaner now.'
  }
  evalError.value = false
  evalDialogVisible.value = true
}

async function submitEvaluation() {
  if (!evalForm.advice.trim()) {
    evalError.value = true
    return
  }
  // TODO: Replace with api.post() submission
  selectedMember.value.isEvaluated = true
  selectedMember.value.teacherAdvice = evalForm.advice
  ElMessage.success('Evaluation finalized. The feedback is now strictly accessible to the student.')
  evalDialogVisible.value = false
}
</script>

<style scoped>
.teacher-workspace { display: flex; flex-direction: column; }
.page-title { margin-bottom: 24px; }
.page-title h2 { font-size: 28px; font-weight: 800; color: #111; margin: 0 0 8px; }
.page-title p { color: #6c7293; margin: 0; font-size: 14px; }

/* HUB TABS */
.hub-tabs-wrapper { display: flex; justify-content: flex-start; margin-bottom: 30px; }
.hub-tabs { display: inline-flex; background-color: #e5cdb2; border-radius: 9999px; padding: 6px; }
.tab-btn { border: none; background: transparent; padding: 10px 24px; border-radius: 9999px; font-size: 15px; font-weight: 700; color: #87613b; cursor: pointer; transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1); }
.tab-btn:hover { color: #3b2b20; }
.tab-btn.active { background-color: #ffffff; color: #d35d43; box-shadow: 0 4px 12px rgba(0,0,0,0.06); }

/* CARDS vs ROSTER */
.project-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(350px, 1fr)); gap: 24px; }

/* Special styling for active roster makes healthy members cleaner */
.project-card {
  position: relative; background: white; border-radius: 16px; padding: 24px; display: flex; flex-direction: column; overflow: hidden;
  border: 1px solid #efe7db; transition: box-shadow 0.3s ease; box-shadow: 0 2px 10px rgba(0,0,0,0.02);
}
.warning-card { border: 2px solid #ff4757; box-shadow: 0 8px 24px rgba(255, 71, 87, 0.15); }

.card-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 8px; }
.card-header h4 { font-size: 20px; color: #3b2b20; margin: 0; font-weight: 800; }

.status-badge { font-size: 11px; padding: 4px 10px; border-radius: 999px; font-weight: 700; }
.status-badge.active { background: #effff0; color: #1fb922; border:1px solid #1fb922; }
.status-badge.pending_termination { background: #ffe9d9; color: #ff8c3a; }
.status-badge.closed { background: #f0ece8; color: #9a8a7a; }

.teacher-name { color: #9a8a7a; font-size: 13px; font-weight: 600; margin: 0 0 16px 0; }
.card-body { color: #7f756a; font-size: 14px; line-height: 1.6; flex: 1; margin-bottom: 24px; }
.muted-info { color: #aaa; font-style: italic; }
.alert-text { color: #ff4757; background: #fff0f2; padding: 12px; border-radius: 8px; margin-top: 10px; font-size: 13px;}

/* ACTIONS */
.card-actions { display: flex; gap: 12px; margin-top: auto; justify-content: flex-end;}
.center-action { justify-content: center; width: 100%;}
.primary-btn { background: #d35d43; color: white; border: none; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; transition: 0.2s; }
.primary-btn:hover { background: #b04e38;}
.secondary-btn { background: #faf9f6; color: #7f756a; border: 1px solid #efe7db; padding: 10px 20px; border-radius: 12px; font-weight: 600; cursor: pointer; }
.secondary-btn:hover { background: #f0ece8; }
.danger-pulse { animation: pulseWarning 2s infinite; }

@keyframes pulseWarning {
  0% { box-shadow: 0 0 0 0 rgba(255, 71, 87, 0.4); }
  70% { box-shadow: 0 0 0 10px rgba(255, 71, 87, 0); }
  100% { box-shadow: 0 0 0 0 rgba(255, 71, 87, 0); }
}

/* REASON PAPER STYLING */
.reason-paper { background: #fdfaf6; padding: 20px; border-radius: 8px; color: #3b2b20; font-size: 15px; font-family: serif; border-left: 4px solid #d35d43; margin-bottom: 20px; line-height: 1.7;}

/* WATERMARK */
.watermark-overlay { position: absolute; top: 0; left: 0; right: 0; bottom: 0; z-index: 0; pointer-events: none; display: flex; justify-content: center; align-items: center; opacity: 0.12; transform: rotate(-15deg); }
.watermark-text { font-size: 30px; font-weight: 900; color: #2ed573; border: 4px solid #2ed573; padding: 10px 20px; border-radius: 16px; text-transform: uppercase; }

/* EVAL FORM */
.eval-layout { display: flex; flex-direction: column; gap: 24px; }
.form-section { background: #faf9f6; padding: 24px; border-radius: 16px; border: 1px solid #efe7db;}
.form-section h4 { margin-top: 0; color: #3b2b20; font-weight: 800;}
.optional-survey-box { background: #ffffff; border: 1px dashed #ccc; }

/* Modals */
.error-msg { color: #ff4757; font-size: 12px; margin-top: 4px; }

/* Trans */
.fade-slide-enter-active, .fade-slide-leave-active { transition: all 0.3s ease; }
.fade-slide-enter-from { opacity: 0; transform: translateY(10px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-10px); }
</style>
