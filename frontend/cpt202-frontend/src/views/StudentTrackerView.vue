<template>
  <section>
    <section class="page-title">
      <h2>我的申请</h2>
      <p>查看已提交申请、面试进度和最终录取结果。</p>
    </section>

    <section class="overview-grid">
      <div class="stat-card soft-peach">
        <h3>申请总数</h3>
        <div class="stat-number">{{ applicationUsage }}</div>
        <p>{{ remainingText }}</p>
      </div>

      <div class="stat-card soft-blue">
        <h3>面试事项</h3>
        <div class="stat-number">{{ interviewCount }}</div>
        <p>{{ interviewCount }} 个邀请等待回复</p>
      </div>

      <div class="stat-card soft-purple">
        <h3>待处理 Offer</h3>
        <div class="stat-number">{{ waitingCount }}</div>
        <p>等待教师处理或你的确认</p>
      </div>

      <div class="activity-card">
        <h3>申请概览</h3>
        <div class="activity-body">
          <p><strong>已提交：</strong> {{ submittedCount }}</p>
          <p><strong>待面试：</strong> {{ interviewCount }}</p>
          <p><strong>待处理：</strong> {{ waitingCount }}</p>
          <p><strong>已录取：</strong> {{ acceptedCount }}</p>
        </div>
        <button class="primary-btn" @click="router.push('/student/offer')">查看时间线</button>
      </div>
    </section>

    <section class="filter-panel">
      <div class="filter-row">
        <div class="filter-box large-filter">
          <label>Keyword</label>
          <input v-model="keyword" type="text" placeholder="Search an application...">
        </div>

        <div class="filter-box">
          <label>Status</label>
          <select v-model="statusFilter">
            <option value="">All Status</option>
            <option value="PENDING">Submitted</option>
            <option value="PROVISIONAL_ACCEPTED">Offer</option>
            <option value="ACCEPTED">Accepted</option>
            <option value="REJECTED">Rejected</option>
            <option value="WITHDRAWN">Withdrawn</option>
          </select>
        </div>

        <div class="filter-box">
          <label>Sort by</label>
          <select v-model="sortBy">
            <option value="latest">Latest Updated</option>
            <option value="title">Project Title</option>
            <option value="status">Status</option>
          </select>
        </div>
      </div>
    </section>

    <section class="application-table-panel">
      <div class="panel-header">
        <div>
          <h3>Application List</h3>
          <p>Showing {{ filteredApplications.length }} records</p>
        </div>
        <button class="secondary-btn" @click="withdrawAll">Withdraw All</button>
      </div>

      <div class="table-wrapper">
        <div class="table-head">
          <span>Project</span>
          <span>Supervisor</span>
          <span>Submitted</span>
          <span>Status</span>
          <span>Action</span>
        </div>

        <div v-for="application in filteredApplications" :key="application.applicationId" class="table-row">
          <div class="project-info">
            <h4>{{ text(application.projectTitle) }}</h4>
            <p>{{ applicationDetail(application) }}</p>
          </div>
          <span class="table-text">{{ text(application.teacherName) }}</span>
          <span class="table-text">{{ formatDateTime(application.applyTime) }}</span>
          <span class="status" :class="statusCss(application.status)">{{ statusText(application.status) }}</span>
          <div class="action-group">
            <button class="text-btn" @click="respondOrView(application)">View</button>
            <button v-if="canWithdraw(application)" class="text-btn danger-btn" @click="withdrawOne(application.applicationId)">Withdraw</button>
            <button v-else-if="canRespondInterview(application)" class="text-btn" @click="respondInterview(application, true)">Respond</button>
          </div>
        </div>
      </div>
    </section>

    <section class="bottom-grid">
      <div class="panel">
        <div class="panel-header">
          <h3>Recent Updates</h3>
          <button class="text-link" @click="router.push('/student/offer')">See All</button>
        </div>

        <div class="update-list">
          <div v-for="item in updates" :key="item.title" class="update-item">
            <div class="update-dot" :class="item.dot"></div>
            <div>
              <h4>{{ item.title }}</h4>
              <p>{{ item.description }}</p>
            </div>
          </div>
        </div>
      </div>

      <div class="panel">
        <div class="panel-header">
          <h3>Application Tips</h3>
        </div>

        <div class="tips-list">
          <div class="tip-card">
            <h4>Remaining slots</h4>
            <p>{{ remainingText }}</p>
          </div>
          <div class="tip-card">
            <h4>Interview response</h4>
            <p>Respond early to any invitation to avoid missing deadlines.</p>
          </div>
          <div class="tip-card">
            <h4>Offer review</h4>
            <p>Check provisional offers carefully before accepting them.</p>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const router = useRouter()
const { dashboard, fetchDashboard, text, statusText, formatDateTime, canWithdraw, canRespondInterview } = useStudentDashboard()

const keyword = ref('')
const statusFilter = ref('')
const sortBy = ref('latest')

const filteredApplications = computed(() => {
  let list = [...(dashboard.value.applications || [])]
  if (keyword.value.trim()) {
    const query = keyword.value.trim().toLowerCase()
    list = list.filter((item) => text(item.projectTitle).toLowerCase().includes(query) || text(item.teacherName).toLowerCase().includes(query))
  }
  if (statusFilter.value) {
    list = list.filter((item) => item.status === statusFilter.value)
  }
  if (sortBy.value === 'title') {
    list.sort((a, b) => text(a.projectTitle).localeCompare(text(b.projectTitle)))
  } else if (sortBy.value === 'status') {
    list.sort((a, b) => statusText(a.status).localeCompare(statusText(b.status)))
  } else {
    list.sort((a, b) => new Date(b.applyTime || 0) - new Date(a.applyTime || 0))
  }
  return list
})

const interviewCount = computed(() => (dashboard.value.applications || []).filter(canRespondInterview).length)
const waitingCount = computed(() => (dashboard.value.applications || []).filter((item) => item.status === 'PROVISIONAL_ACCEPTED').length)
const submittedCount = computed(() => (dashboard.value.applications || []).filter((item) => item.status === 'PENDING').length)
const acceptedCount = computed(() => (dashboard.value.applications || []).filter((item) => item.status === 'ACCEPTED').length)
const applicationUsage = computed(() => {
  const active = dashboard.value.summary?.activeApplicationCount || 0
  const total = active + (dashboard.value.summary?.remainingSlots || 0)
  return `${active} / ${total}`
})
const remainingText = computed(() => `${dashboard.value.summary?.remainingSlots || 0} application slots remaining`)
const updates = computed(() =>
  filteredApplications.value.slice(0, 3).map((item, index) => ({
    title: `${statusText(item.status)} update`,
    description: `${text(item.projectTitle)} · ${formatDateTime(item.applyTime)}`,
    dot: ['red', 'blue', 'purple'][index] || 'blue'
  }))
)

function applicationDetail(application) {
  if (application.interviewSlots?.length && application.interviewAccepted == null) return 'Interview invitation received'
  if (application.offerExpireAt) return `Offer expires ${formatDateTime(application.offerExpireAt)}`
  return `Application ID: ${application.applicationId}`
}

function statusCss(status) {
  if (status === 'PENDING') return 'submitted'
  if (status === 'PROVISIONAL_ACCEPTED') return 'waiting'
  if (status === 'ACCEPTED') return 'interview'
  return 'draft'
}

async function withdrawOne(applicationId) {
  try {
    const response = await api.post(`/flow/student/applications/${applicationId}/withdraw`)
    ElMessage.success(response.data?.message || 'Application withdrawn.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Withdraw failed.')
  }
}

async function withdrawAll() {
  try {
    const response = await api.post('/flow/student/applications/withdraw-all')
    ElMessage.success(response.data?.message || 'Pending applications withdrawn.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Withdraw all failed.')
  }
}

async function respondInterview(application, accepted) {
  try {
    const response = await api.post(`/flow/student/applications/${application.applicationId}/interview-response`, {
      accepted,
      selectedSlot: application.interviewSlots?.[0] || null
    })
    ElMessage.success(response.data?.message || 'Interview response submitted.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Interview response failed.')
  }
}

function respondOrView(application) {
  if (canRespondInterview(application)) {
    respondInterview(application, true)
    return
  }
  router.push('/student/offer')
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../website_template/student_web/my-applications.css"></style>
<style scoped>
.text-link {
  border: none;
  background: none;
  color: #ff6767;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}
</style>
