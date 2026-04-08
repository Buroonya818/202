<template>
  <section class="workspace">
    <section class="page-header">
      <div>
        <p class="eyebrow">教师流程</p>
        <h2>申请审批中心</h2>
        <p class="subcopy">查看申请人、安排面试、分配角色并发放录取或拒信。</p>
      </div>
      <div class="header-actions">
        <div v-if="dashboard.policy?.blindRecruiting" class="policy-chip warning">盲审已开启</div>
        <div v-if="dashboard.policy?.secondRoundEnabled" class="policy-chip">二轮征集已开启</div>
        <el-button plain @click="fetchDashboard">刷新</el-button>
      </div>
    </section>

    <section class="filters">
      <el-select v-model="filters.projectCode" clearable placeholder="选择项目" @change="fetchDashboard">
        <el-option v-for="item in dashboard.projects || []" :key="item.projectCode" :label="item.title" :value="item.projectCode" />
      </el-select>
      <el-select :disabled="dashboard.policy?.blindRecruiting" v-model="filters.department" clearable placeholder="按院系筛选" @change="fetchDashboard">
        <el-option v-for="item in dashboard.departments || []" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select :disabled="dashboard.policy?.blindRecruiting" v-model="filters.major" clearable placeholder="按专业筛选" @change="fetchDashboard">
        <el-option v-for="item in dashboard.majors || []" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select :disabled="dashboard.policy?.blindRecruiting" v-model="filters.grade" clearable placeholder="按年级筛选" @change="fetchDashboard">
        <el-option v-for="item in dashboard.grades || []" :key="item" :label="item" :value="item" />
      </el-select>
    </section>

    <section class="project-grid">
      <article v-for="project in dashboard.projects || []" :key="project.projectCode" class="project-card">
        <h3>{{ project.title }}</h3>
        <p>{{ project.projectCode }}</p>
        <div class="meta-row">
          <span>名额 {{ project.capacity }}</span>
          <span>成员 {{ project.currentMembers }}</span>
        </div>
        <div class="meta-row">
          <span>Offer 上限 {{ project.offerLimit }}</span>
          <span>已发 Offer {{ project.activeOfferCount }}</span>
        </div>
        <el-button text type="primary" @click="filters.projectCode = project.projectCode; fetchDashboard()">查看申请人</el-button>
      </article>
    </section>

    <section v-if="!(dashboard.applications || []).length" class="empty-panel">
      当前筛选条件下没有申请记录。
    </section>

    <section v-for="application in dashboard.applications || []" :key="application.applicationId" class="application-card">
      <div class="card-top">
        <div>
          <h3>{{ application.student?.name || '匿名候选人' }}</h3>
          <p>{{ application.projectTitle }}</p>
        </div>
        <div class="status-wrap">
          <el-tag :type="statusType(application.status)">{{ application.status }}</el-tag>
          <span class="muted">{{ formatDate(application.applyTime) }}</span>
        </div>
      </div>

      <div class="detail-grid">
        <div class="detail-item">
          <strong>学术信息</strong>
          <p>{{ academicLine(application.student) }}</p>
        </div>
        <div class="detail-item">
          <strong>技能</strong>
          <p>{{ joinList(application.student?.skills) || '未提供' }}</p>
        </div>
        <div class="detail-item">
          <strong>所选简历</strong>
          <p>{{ application.selectedResumeUrl || '未选择' }}</p>
        </div>
        <div class="detail-item">
          <strong>角色</strong>
          <p>{{ application.assignedRole || 'MEMBER' }}</p>
        </div>
      </div>

      <div class="cover-box">
        <strong>申请理由</strong>
        <p>{{ application.coverLetter || '未填写申请理由。' }}</p>
        <p v-if="application.secondRoundApplication" class="muted">这是二轮征集申请，无需面试，发放录取后将直接生效。</p>
      </div>

      <div v-if="application.interviewSlots?.length" class="interview-box">
        <strong>面试状态</strong>
        <p>{{ application.interviewSlots.join(' / ') }}</p>
        <p v-if="application.interviewAccepted === true">学生已接受：{{ application.selectedInterviewSlot }}</p>
        <p v-else-if="application.interviewAccepted === false">学生已拒绝候选面试时间。</p>
        <p v-else>等待学生回复。</p>
      </div>

      <div class="action-row">
        <el-select v-model="roleDrafts[application.applicationId]" placeholder="分配角色" @change="assignRole(application)">
          <el-option label="普通成员" value="MEMBER" />
          <el-option label="组长" value="GROUP_LEADER" />
        </el-select>
        <el-button v-if="canInviteInterview(application)" plain @click="openInterviewDialog(application)">安排面试</el-button>
        <el-button v-if="canIssueOffer(application)" type="success" @click="submitDecision(application, 'offer')">发放录取</el-button>
        <el-button v-if="canIssueReject(application)" type="danger" plain @click="submitDecision(application, 'reject')">发送拒信</el-button>
      </div>
    </section>

    <el-dialog v-model="interviewDialogVisible" title="安排面试" width="640px">
      <div v-if="currentInterviewApplication" class="dialog-copy">
        <h3>{{ currentInterviewApplication.student?.name }}</h3>
        <p>{{ currentInterviewApplication.projectTitle }}</p>
      </div>

      <div class="dialog-form">
        <el-date-picker v-model="slotDraft.date" type="date" value-format="YYYY-MM-DD" placeholder="日期" />
        <el-select v-model="slotDraft.time" placeholder="时间">
          <el-option v-for="item in timeOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button type="primary" plain @click="appendSlot">添加候选时间</el-button>
      </div>

      <div class="slot-list">
        <div v-for="(slot, index) in interviewSlots" :key="slot" class="slot-row">
          <span>{{ slot }}</span>
          <el-button text type="danger" @click="removeSlot(index)">删除</el-button>
        </div>
      </div>

      <template #footer>
        <el-button @click="interviewDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="sendInterview">发送邀请</el-button>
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
  return [student.department, student.major, student.grade].filter(Boolean).join(' / ') || '盲审模式下已隐藏'
}

function canInviteInterview(application) {
  return application.status === 'PENDING' && !application.secondRoundApplication && !application.interviewSlots?.length
}

function canIssueOffer(application) {
  return application.status === 'PENDING' && (application.secondRoundApplication || application.interviewAccepted === true)
}

function canIssueReject(application) {
  return application.status === 'PENDING' && (application.secondRoundApplication || application.interviewAccepted != null)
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
    ElMessage.warning('请先选择日期和时间。')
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
    ElMessage.warning('请至少提供两个候选时间。')
    return
  }
  try {
    const response = await api.post(`/flow/teacher/applications/${currentInterviewApplication.value.applicationId}/interview`, {
      slots: interviewSlots.value
    })
    ElMessage.success(response.data?.message || '面试邀请已发送。')
    interviewDialogVisible.value = false
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '面试邀请发送失败。')
  }
}

async function submitDecision(application, decision) {
  try {
    const response = await api.post('/flow/teacher/offers', {
      projectCode: application.projectCode,
      offerApplicationIds: decision === 'offer' ? [application.applicationId] : [],
      rejectApplicationIds: decision === 'reject' ? [application.applicationId] : []
    })
    ElMessage.success(response.data?.message || '审批结果已保存。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '审批失败。')
  }
}

async function assignRole(application) {
  try {
    const response = await api.post(`/flow/teacher/applications/${application.applicationId}/role`, {
      role: roleDrafts[application.applicationId]
    })
    ElMessage.success(response.data?.message || '角色已更新。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '角色更新失败。')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.page-header, .filters, .project-card, .application-card, .empty-panel {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 22px;
}
.page-header { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
.eyebrow { margin: 0 0 8px; color: #c98a4b; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.subcopy, .muted { color: #7d8198; }
.header-actions { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.policy-chip {
  padding: 10px 14px; border-radius: 999px; background: #eef6ff; color: #4168b2; font-weight: 700;
}
.policy-chip.warning { background: #fff4e8; color: #bf6f24; }
.filters, .project-grid { display: grid; gap: 14px; }
.filters { grid-template-columns: repeat(4, minmax(0, 1fr)); }
.project-grid { grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); }
.project-card { background: #fffaf6; }
.meta-row { display: flex; justify-content: space-between; color: #6d7388; margin-top: 10px; font-size: 14px; }
.application-card { display: grid; gap: 16px; }
.card-top, .action-row, .dialog-form, .slot-row { display: flex; justify-content: space-between; gap: 12px; }
.status-wrap { display: grid; justify-items: end; gap: 8px; }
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
  .page-header, .card-top, .action-row, .dialog-form, .slot-row { flex-direction: column; }
  .status-wrap { justify-items: start; }
}
@media (max-width: 720px) {
  .filters, .detail-grid { grid-template-columns: 1fr; }
}
</style>
