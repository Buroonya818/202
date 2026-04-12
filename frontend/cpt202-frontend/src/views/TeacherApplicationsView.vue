<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Teacher Workflow</p>
        <h2>Application review center</h2>
        <p class="muted">Interview scheduling, decisions, and special admin-approved applications are managed here.</p>
      </div>
      <el-button plain @click="fetchDashboard">Refresh</el-button>
    </section>

    <section class="filters">
      <el-select v-model="filters.projectCode" clearable placeholder="Project" @change="fetchDashboard">
        <el-option v-for="item in dashboard.projects || []" :key="item.projectCode" :label="item.title" :value="item.projectCode" />
      </el-select>
      <el-select v-model="filters.department" :disabled="dashboard.policy?.blindRecruiting" clearable placeholder="Department" @change="fetchDashboard">
        <el-option v-for="item in dashboard.departments || []" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="filters.major" :disabled="dashboard.policy?.blindRecruiting" clearable placeholder="Major" @change="fetchDashboard">
        <el-option v-for="item in dashboard.majors || []" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="filters.grade" :disabled="dashboard.policy?.blindRecruiting" clearable placeholder="Grade" @change="fetchDashboard">
        <el-option v-for="item in dashboard.grades || []" :key="item" :label="item" :value="item" />
      </el-select>
    </section>

    <section class="project-grid">
      <article v-for="project in dashboard.projects || []" :key="project.projectCode" class="project-card">
        <h3>{{ project.title }}</h3>
        <p>{{ project.projectCode }}</p>
        <div class="meta-row">
          <span>Capacity {{ project.capacity }}</span>
          <span>Members {{ project.currentMembers }}</span>
        </div>
        <div class="meta-row">
          <span>Offer limit {{ project.offerLimit }}</span>
          <span>Issued {{ project.activeOfferCount }}</span>
        </div>
        <el-button text type="primary" @click="selectProject(project.projectCode)">Review applications</el-button>
      </article>
    </section>

    <section v-if="!(dashboard.applications || []).length" class="empty-panel">
      No application records match the current filter.
    </section>

    <section v-for="application in dashboard.applications || []" :key="application.applicationId" class="application-card">
      <div class="card-top">
        <div>
          <h3>{{ application.student?.name || 'Anonymous Candidate' }}</h3>
          <p>{{ application.projectTitle }}</p>
        </div>
        <div class="status-wrap">
          <el-tag :type="statusType(application.status)">{{ application.status }}</el-tag>
          <span class="muted">{{ formatDate(application.applyTime) }}</span>
        </div>
      </div>

      <div class="badges">
        <el-tag v-if="application.secondRoundApplication" type="warning">Second-round application</el-tag>
        <el-tag v-if="application.specialApproval" type="danger">Approved by admin special request</el-tag>
      </div>

      <div class="detail-grid">
        <div class="detail-item">
          <strong>Academic profile</strong>
          <p>{{ academicLine(application.student) }}</p>
        </div>
        <div class="detail-item">
          <strong>Skills</strong>
          <p>{{ joinList(application.student?.skills) || 'Not provided' }}</p>
        </div>
        <div class="detail-item">
          <strong>Resume</strong>
          <p>{{ application.selectedResumeUrl || 'Not selected' }}</p>
        </div>
        <div class="detail-item">
          <strong>Assigned role</strong>
          <p>{{ application.assignedRole || 'MEMBER' }}</p>
        </div>
      </div>

      <div class="cover-box">
        <strong>Statement</strong>
        <p>{{ application.coverLetter || 'No application statement submitted.' }}</p>
        <p v-if="application.note" class="muted">{{ application.note }}</p>
      </div>

      <div v-if="application.interviewSlots?.length" class="interview-box">
        <strong>Interview status</strong>
        <p>{{ application.interviewSlots.join(' / ') }}</p>
        <p v-if="application.interviewAccepted === true">Student accepted: {{ application.selectedInterviewSlot }}</p>
        <p v-else-if="application.interviewAccepted === false">Student declined all provided slots.</p>
        <p v-else>Waiting for student response.</p>
      </div>

      <div class="action-row">
        <el-select v-model="roleDrafts[application.applicationId]" placeholder="Assign role" @change="assignRole(application)">
          <el-option label="Member" value="MEMBER" />
          <el-option label="Group Leader" value="GROUP_LEADER" />
        </el-select>
        <el-button v-if="canInviteInterview(application)" plain @click="openInterviewDialog(application)">Schedule interview</el-button>
        <el-button v-if="canIssueOffer(application)" type="success" @click="submitDecision(application, 'offer')">Issue offer</el-button>
        <el-button v-if="canIssueReject(application)" type="danger" plain @click="submitDecision(application, 'reject')">Reject</el-button>
      </div>
    </section>

    <el-dialog v-model="interviewDialogVisible" title="Schedule interview" width="640px">
      <div v-if="currentInterviewApplication" class="dialog-copy">
        <h3>{{ currentInterviewApplication.student?.name }}</h3>
        <p>{{ currentInterviewApplication.projectTitle }}</p>
      </div>

      <div class="dialog-form">
        <el-date-picker v-model="slotDraft.date" type="date" value-format="YYYY-MM-DD" placeholder="Date" />
        <el-select v-model="slotDraft.time" placeholder="Time">
          <el-option v-for="item in timeOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button type="primary" plain @click="appendSlot">Add slot</el-button>
      </div>

      <div class="slot-list">
        <div v-for="(slot, index) in interviewSlots" :key="slot" class="slot-row">
          <span>{{ slot }}</span>
          <el-button text type="danger" @click="removeSlot(index)">Remove</el-button>
        </div>
      </div>

      <template #footer>
        <el-button @click="interviewDialogVisible = false">Cancel</el-button>
        <el-button type="primary" @click="sendInterview">Send invitation</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const dashboard = ref({})
const filters = reactive({ projectCode: '', department: '', major: '', grade: '' })
const roleDrafts = reactive({})
const interviewDialogVisible = ref(false)
const currentInterviewApplication = ref(null)
const interviewSlots = ref([])
const slotDraft = reactive({ date: '', time: '' })
const timeOptions = ['09:00', '09:30', '10:00', '10:30', '11:00', '11:30', '13:30', '14:00', '14:30', '15:00', '15:30', '16:00']

async function fetchDashboard() {
  const response = await api.get('/flow/teacher/dashboard', { params: filters })
  dashboard.value = response.data?.data || {}
  for (const application of dashboard.value.applications || []) {
    roleDrafts[application.applicationId] = application.assignedRole || 'MEMBER'
  }
}

function selectProject(projectCode) {
  filters.projectCode = projectCode
  fetchDashboard()
}

function statusType(status) {
  if (status === 'ACCEPTED') return 'success'
  if (status === 'PROVISIONAL_ACCEPTED') return 'warning'
  if (status === 'REJECTED' || status === 'WITHDRAWN') return 'danger'
  return 'info'
}

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

function joinList(values) {
  return (values || []).join(', ')
}

function academicLine(student = {}) {
  return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || 'Hidden in blind recruiting mode'
}

function canInviteInterview(application) {
  return application.status === 'PENDING' && !application.secondRoundApplication && !application.specialApproval && !application.interviewSlots?.length
}

function canIssueOffer(application) {
  return application.status === 'PENDING' && (application.secondRoundApplication || application.specialApproval || application.interviewAccepted === true)
}

function canIssueReject(application) {
  return application.status === 'PENDING' && (application.secondRoundApplication || application.specialApproval || application.interviewAccepted != null)
}

function openInterviewDialog(application) {
  currentInterviewApplication.value = application
  interviewSlots.value = [...(application.interviewSlots || [])]
  slotDraft.date = ''
  slotDraft.time = ''
  interviewDialogVisible.value = true
}

function appendSlot() {
  if (!slotDraft.date || !slotDraft.time) {
    ElMessage.warning('Please choose both date and time.')
    return
  }
  const slot = `${slotDraft.date} ${slotDraft.time}`
  if (!interviewSlots.value.includes(slot)) {
    interviewSlots.value.push(slot)
  }
  slotDraft.date = ''
  slotDraft.time = ''
}

function removeSlot(index) {
  interviewSlots.value.splice(index, 1)
}

async function sendInterview() {
  if (!currentInterviewApplication.value) return
  if (interviewSlots.value.length < 2) {
    ElMessage.warning('Please provide at least two candidate time slots.')
    return
  }
  try {
    const response = await api.post(`/flow/teacher/applications/${currentInterviewApplication.value.applicationId}/interview`, {
      slots: interviewSlots.value
    })
    ElMessage.success(response.data?.message || 'Interview invitation sent.')
    interviewDialogVisible.value = false
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to send interview invitation.')
  }
}

async function submitDecision(application, decision) {
  try {
    const response = await api.post('/flow/teacher/offers', {
      projectCode: application.projectCode,
      offerApplicationIds: decision === 'offer' ? [application.applicationId] : [],
      rejectApplicationIds: decision === 'reject' ? [application.applicationId] : []
    })
    ElMessage.success(response.data?.message || 'Decision saved.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to process application.')
  }
}

async function assignRole(application) {
  try {
    const response = await api.post(`/flow/teacher/applications/${application.applicationId}/role`, {
      role: roleDrafts[application.applicationId]
    })
    ElMessage.success(response.data?.message || 'Role updated.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to update role.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .filters, .project-card, .application-card, .empty-panel {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 22px;
}
.hero-card { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
.eyebrow { margin: 0 0 8px; color: #c98a4b; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.filters, .project-grid { display: grid; gap: 14px; }
.filters { grid-template-columns: repeat(4, minmax(0, 1fr)); }
.project-grid { grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); }
.project-card { background: #fffaf6; }
.meta-row { display: flex; justify-content: space-between; color: #6d7388; margin-top: 10px; font-size: 14px; }
.application-card { display: grid; gap: 16px; }
.card-top, .action-row, .dialog-form, .slot-row { display: flex; justify-content: space-between; gap: 12px; }
.status-wrap { display: grid; justify-items: end; gap: 8px; }
.badges { display: flex; gap: 10px; flex-wrap: wrap; }
.detail-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.detail-item, .cover-box, .interview-box {
  border-radius: 18px; background: #f8f9ff; padding: 16px;
}
.cover-box, .interview-box { line-height: 1.7; }
.action-row { flex-wrap: wrap; align-items: center; }
.dialog-copy { margin-bottom: 16px; }
.slot-list { display: grid; gap: 10px; }
@media (max-width: 1000px) {
  .filters, .detail-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .hero-card, .card-top, .action-row, .dialog-form, .slot-row { flex-direction: column; }
  .status-wrap { justify-items: start; }
}
@media (max-width: 720px) {
  .filters, .detail-grid { grid-template-columns: 1fr; }
}
</style>
