<template>
  <section class="workspace">
    <div class="panel hero-panel">
      <div>
        <p class="panel-tag">教师端</p>
        <h2>{{ text(dashboard.teacher?.name) || '教师' }}</h2>
        <p class="muted">{{ text(dashboard.teacher?.department) }} · {{ text(dashboard.teacher?.email) }}</p>
      </div>

      <div class="summary-grid">
        <div class="summary-card">
          <span>总申请数</span>
          <strong>{{ dashboard.summary?.totalApplications || 0 }}</strong>
        </div>
        <div class="summary-card">
          <span>当前录取意向</span>
          <strong>{{ dashboard.summary?.totalOffers || 0 }}</strong>
        </div>
        <div class="summary-card">
          <span>已录取</span>
          <strong>{{ dashboard.summary?.totalAccepted || 0 }}</strong>
        </div>
        <div class="summary-card">
          <span>候补中</span>
          <strong>{{ dashboard.summary?.totalWaitlisted || 0 }}</strong>
        </div>
      </div>
    </div>

    <div class="content-grid">
      <div class="panel">
        <div class="panel-head">
          <div>
            <p class="panel-tag">筛选与处理</p>
            <h3>申请审核工作台</h3>
          </div>
          <el-button plain @click="fetchDashboard">刷新</el-button>
        </div>

        <div class="filters">
          <el-select v-model="filters.projectCode" placeholder="选择项目" clearable @change="fetchDashboard">
            <el-option
              v-for="item in dashboard.projects || []"
              :key="item.projectCode"
              :label="text(item.title)"
              :value="item.projectCode"
            />
          </el-select>
          <el-select v-model="filters.department" placeholder="院系筛选" clearable @change="fetchDashboard">
            <el-option v-for="item in displayList(dashboard.departments)" :key="item" :label="item" :value="item" />
          </el-select>
          <el-select v-model="filters.major" placeholder="专业筛选" clearable @change="fetchDashboard">
            <el-option v-for="item in displayList(dashboard.majors)" :key="item" :label="item" :value="item" />
          </el-select>
          <el-select v-model="filters.grade" placeholder="年级筛选" clearable @change="fetchDashboard">
            <el-option v-for="item in dashboard.grades || []" :key="item" :label="gradeText(item)" :value="item" />
          </el-select>
        </div>

        <div class="project-summary">
          <article
            v-for="project in dashboard.projects || []"
            :key="project.projectCode"
            class="project-card"
            :class="{ active: filters.projectCode === project.projectCode }"
          >
            <strong>{{ text(project.title) }}</strong>
            <span>{{ project.projectCode }}</span>
            <span>名额 {{ project.capacity }} · 已入组 {{ project.currentMembers }}</span>
            <span>录取上限 {{ project.offerLimit }} · 已发 {{ project.activeOfferCount }}</span>
            <span>候补人数 {{ project.waitlistCount }}</span>
          </article>
        </div>

        <div v-if="!visibleApplications.length" class="empty-state">当前筛选条件下没有申请记录。</div>

        <div v-for="application in visibleApplications" :key="application.applicationId" class="application-card">
          <div class="app-top">
            <div>
              <h4>{{ text(application.student.name) }}</h4>
              <p class="muted">
                {{ text(application.projectTitle) }} · {{ text(application.student.department) }} ·
                {{ text(application.student.major) }} · {{ gradeText(application.student.grade) }}
              </p>
            </div>
            <el-tag :type="statusTag(application.status)">{{ statusText(application.status) }}</el-tag>
          </div>

          <p class="muted">技能：{{ displayList(application.student.skills).join('、') || '暂无' }}</p>
          <p class="muted">简历：{{ text(application.selectedResumeUrl) }}</p>
          <p class="cover-letter">申请动机：{{ text(application.coverLetter) }}</p>

          <div v-if="application.interviewSlots?.length" class="slot-box">
            <strong>候选面试时间</strong>
            <span>{{ displayList(application.interviewSlots).join(' / ') }}</span>
            <span v-if="application.selectedInterviewSlot">学生已确认：{{ text(application.selectedInterviewSlot) }}</span>
          </div>

          <div class="action-grid">
            <el-select
              v-model="roleDrafts[application.applicationId]"
              placeholder="分配角色"
              @change="assignRole(application)"
            >
              <el-option label="普通成员" value="MEMBER" />
              <el-option label="组长候选人" value="GROUP_LEADER" />
            </el-select>

            <el-button v-if="canInviteInterview(application.status)" plain @click="openInterviewDialog(application)">
              发送面试邀请
            </el-button>

            <el-button
              v-if="canIssueDecision(application.status)"
              type="success"
              @click="submitSingleDecision(application, 'OFFER')"
            >
              发放录取通知
            </el-button>

            <el-button
              v-if="canIssueDecision(application.status)"
              type="warning"
              plain
              @click="submitSingleDecision(application, 'WAITLIST')"
            >
              加入候补
            </el-button>

            <el-button
              v-if="canIssueDecision(application.status)"
              type="danger"
              plain
              @click="submitSingleDecision(application, 'REJECT')"
            >
              发拒信
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="interviewDialogVisible" width="640px" title="安排面试">
      <div v-if="currentInterviewApplication" class="dialog-copy">
        <h3>{{ text(currentInterviewApplication.student.name) }}</h3>
        <p class="muted">{{ text(currentInterviewApplication.projectTitle) }}</p>
      </div>

      <div class="picker-panel">
        <el-date-picker
          v-model="slotDraft.date"
          type="date"
          placeholder="选择日期"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
        />
        <el-select v-model="slotDraft.time" placeholder="选择时间">
          <el-option v-for="item in timeOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button type="primary" plain @click="appendSlot">添加备选时间</el-button>
      </div>

      <div class="slot-list">
        <div v-for="(slot, index) in interviewSlots" :key="slot + index" class="slot-row">
          <span>{{ slot }}</span>
          <el-button plain type="danger" @click="removeSlot(index)">删除</el-button>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const dashboard = ref({})
const filters = reactive({
  projectCode: '',
  department: '',
  major: '',
  grade: ''
})
const roleDrafts = reactive({})
const interviewDialogVisible = ref(false)
const currentInterviewApplication = ref(null)
const interviewSlots = ref([])
const slotDraft = reactive({
  date: '',
  time: ''
})

const timeOptions = ['09:00', '09:30', '10:00', '10:30', '11:00', '11:30', '13:30', '14:00', '14:30', '15:00', '15:30', '16:00', '16:30', '17:00']
const visibleApplications = computed(() => dashboard.value.applications || [])

async function fetchDashboard() {
  const response = await api.get('/flow/teacher/dashboard', { params: filters })
  dashboard.value = response.data?.data || {}

  for (const application of dashboard.value.applications || []) {
    roleDrafts[application.applicationId] = application.assignedRole || 'MEMBER'
  }
}

function canInviteInterview(status) {
  return ['PENDING', 'INTERVIEW_INVITED', 'INTERVIEW_DECLINED'].includes(status)
}

function canIssueDecision(status) {
  return ['INTERVIEW_ACCEPTED', 'WAITLISTED', 'OFFERED'].includes(status)
}

function openInterviewDialog(application) {
  currentInterviewApplication.value = application
  interviewSlots.value = displayList(application.interviewSlots)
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
  if (interviewSlots.value.includes(slot)) {
    ElMessage.warning('该面试时间已存在。')
    return
  }

  interviewSlots.value.push(slot)
  slotDraft.date = ''
  slotDraft.time = ''
}

function removeSlot(index) {
  interviewSlots.value.splice(index, 1)
}

async function sendInterview() {
  if (!currentInterviewApplication.value) {
    return
  }

  if (!interviewSlots.value.length) {
    ElMessage.warning('请至少提供一个备选时间。')
    return
  }

  try {
    const response = await api.post(
      `/flow/teacher/applications/${currentInterviewApplication.value.applicationId}/interview`,
      { slots: interviewSlots.value }
    )
    ElMessage.success(response.data?.message || '面试邀请已发送。')
    interviewDialogVisible.value = false
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '发送面试邀请失败。')
  }
}

async function submitSingleDecision(application, decision) {
  try {
    const payload = {
      projectCode: application.projectCode,
      offerApplicationIds: decision === 'OFFER' ? [application.applicationId] : [],
      waitlistApplicationIds: decision === 'WAITLIST' ? [application.applicationId] : [],
      rejectApplicationIds: decision === 'REJECT' ? [application.applicationId] : []
    }
    const response = await api.post('/flow/teacher/offers', payload)
    ElMessage.success(response.data?.message || '处理成功。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '处理失败。')
  }
}

async function assignRole(application) {
  try {
    const response = await api.post(`/flow/teacher/applications/${application.applicationId}/role`, {
      role: roleDrafts[application.applicationId]
    })
    ElMessage.success(response.data?.message || '角色分配已更新。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '角色分配失败。')
  }
}

function statusText(status) {
  const map = {
    PENDING: '待处理',
    INTERVIEW_INVITED: '待学生确认面试',
    INTERVIEW_ACCEPTED: '已接受面试',
    INTERVIEW_DECLINED: '已拒绝面试',
    WAITLISTED: '候补中',
    OFFERED: '已发录取通知',
    ACCEPTED: '已确认录取',
    REJECTED: '已拒绝',
    WITHDRAWN: '已撤回',
    INVALIDATED: '已作废'
  }
  return map[status] || status
}

function statusTag(status) {
  if (['ACCEPTED', 'OFFERED'].includes(status)) return 'success'
  if (['WAITLISTED', 'INTERVIEW_INVITED', 'INTERVIEW_ACCEPTED'].includes(status)) return 'warning'
  if (['REJECTED', 'WITHDRAWN', 'INVALIDATED', 'INTERVIEW_DECLINED'].includes(status)) return 'danger'
  return 'info'
}

function gradeText(value) {
  const map = {
    FRESHMAN: '大一',
    SOPHOMORE: '大二',
    JUNIOR: '大三',
    SENIOR: '大四',
    GRADUATE: '研究生'
  }
  return map[value] || value || '未填写'
}

function text(value) {
  if (typeof value !== 'string') {
    return value || ''
  }
  return value.replace(/\\u([0-9a-fA-F]{4})/g, (_, hex) => String.fromCharCode(parseInt(hex, 16)))
}

function displayList(values) {
  return (values || []).map((item) => text(item)).filter(Boolean)
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace {
  padding: 24px;
  color: #1f2937;
}

.panel {
  padding: 22px;
  border: 1px solid rgba(245, 158, 11, 0.12);
  border-radius: 24px;
  background: #fff;
}

.hero-panel {
  background:
    radial-gradient(circle at top right, rgba(251, 191, 36, 0.16), transparent 26%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.98), rgba(255, 247, 237, 0.94));
}

.panel-tag,
.panel h2,
.panel h3,
.muted,
.application-card h4,
.cover-letter {
  margin: 0;
}

.panel-tag {
  color: #c2410c;
  font-size: 0.75rem;
  letter-spacing: 0.12em;
}

.panel h2,
.panel h3 {
  margin-top: 8px;
}

.muted {
  color: #78716c;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.summary-card {
  display: grid;
  gap: 8px;
  padding: 16px;
  border-radius: 18px;
  background: rgba(255, 251, 235, 0.92);
}

.summary-card strong {
  font-size: 1.55rem;
}

.content-grid {
  margin-top: 18px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.filters {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 16px;
}

.project-summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.project-card {
  display: grid;
  gap: 6px;
  padding: 16px;
  border: 1px solid rgba(254, 215, 170, 0.9);
  border-radius: 18px;
  background: #fffbeb;
}

.project-card.active {
  border-color: #f59e0b;
  box-shadow: 0 14px 28px rgba(249, 115, 22, 0.12);
}

.application-card {
  margin-top: 18px;
  padding: 18px;
  border: 1px solid rgba(231, 229, 228, 0.9);
  border-radius: 20px;
  background: #fffdfa;
}

.app-top,
.action-grid,
.picker-panel,
.slot-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.cover-letter {
  margin-top: 12px;
  color: #44403c;
  line-height: 1.7;
}

.slot-box {
  display: grid;
  gap: 8px;
  margin-top: 12px;
  padding: 14px;
  border-radius: 16px;
  background: #fffbeb;
}

.action-grid {
  margin-top: 14px;
  align-items: center;
  flex-wrap: wrap;
}

.empty-state {
  margin-top: 18px;
  padding: 18px;
  border-radius: 18px;
  background: #fffbeb;
  color: #78716c;
}

.dialog-copy {
  margin-bottom: 16px;
}

.picker-panel {
  align-items: center;
  margin-bottom: 16px;
}

.slot-list {
  display: grid;
  gap: 10px;
}

@media (max-width: 1100px) {
  .summary-grid,
  .filters {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .action-grid,
  .app-top,
  .picker-panel,
  .slot-row {
    flex-direction: column;
  }
}

@media (max-width: 720px) {
  .workspace {
    padding: 16px;
  }

  .summary-grid,
  .filters {
    grid-template-columns: 1fr;
  }
}
</style>
