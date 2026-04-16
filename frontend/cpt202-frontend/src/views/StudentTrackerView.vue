<template>
  <section class="tracker-hub-container">
    <section class="page-title">
      <h2>我的申请</h2>
      <p>统一管理您的项目收藏、申请投递、面试邀约与最终录取结果。</p>
    </section>

    <!-- Hub Tabs (Segmented Control style) -->
    <div class="hub-tabs-wrapper">
      <div class="hub-tabs">
        <button class="tab-btn" :class="{ active: activeTab === 'tracker' }" @click="activeTab = 'tracker'">
          申请追踪
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'favorites' }" @click="activeTab = 'favorites'">
          我的收藏
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'offer' }" @click="activeTab = 'offer'">
          面试与录取
        </button>
      </div>
    </div>

    <transition name="fade-slide" mode="out-in">
      
      <!-- TAB 1: ORIGINAL TRACKER CONTENT -->
      <div v-if="activeTab === 'tracker'" key="tracker" class="tab-content-area">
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
            <button class="primary-btn" @click="activeTab = 'offer'">查看时间线</button>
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
                <button class="text-btn" @click="router.push({ name: 'student-project-detail', params: { projectCode: application.projectCode } })">Project</button>
                <button class="text-btn" @click="respondOrView(application)">View</button>
                <button v-if="canWithdraw(application)" class="text-btn danger-btn" @click="withdrawOne(application.applicationId)">Withdraw</button>
                <button v-else-if="canRespondInterview(application)" class="text-btn" @click="respondInterview(application, true)">Respond</button>
              </div>
            </div>
          </div>
        </section>

        <section class="bottom-grid" style="grid-template-columns: 1fr;">
          <div class="panel">
            <div class="panel-header">
              <h3>Recent Updates</h3>
              <button class="text-link" @click="activeTab = 'offer'">See All Details</button>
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
        </section>
      </div>

      <!-- TAB 2: FAVORITES COMPONENT -->
      <StudentFavoritesView v-else-if="activeTab === 'favorites'" key="favorites" class="tab-content-area" />

      <!-- TAB 3: OFFER COMPONENT -->
      <StudentOfferView v-else-if="activeTab === 'offer'" key="offer" class="tab-content-area" />

    </transition>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

import StudentFavoritesView from './StudentFavoritesView.vue'
import StudentOfferView from './StudentOfferView.vue'

const router = useRouter()
const { dashboard, fetchDashboard, text, statusText, formatDateTime, canWithdraw, canRespondInterview } = useStudentDashboard()

const activeTab = ref('tracker')

const filteredApplications = computed(() => {
  const list = [...(dashboard.value.applications || [])]
  list.sort((a, b) => new Date(b.applyTime || 0) - new Date(a.applyTime || 0))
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
  activeTab.value = 'offer'
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../website_template/student_web/my-applications.css"></style>
<style scoped>
.tracker-hub-container {
  display: flex;
  flex-direction: column;
}

/* HUB TABS STYLE (Apple segmented control aesthetic) */
.hub-tabs-wrapper {
  display: flex;
  justify-content: flex-start;
  margin-bottom: 30px;
}

.hub-tabs {
  display: inline-flex;
  background-color: #ececf3;
  border-radius: 9999px;
  padding: 6px;
}

.tab-btn {
  border: none;
  background: transparent;
  padding: 10px 24px;
  border-radius: 9999px;
  font-size: 15px;
  font-weight: 700;
  color: #8c90a8;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.tab-btn:hover {
  color: #28305f;
}

.tab-btn.active {
  background-color: #ffffff;
  color: #ff6767;
  box-shadow: 0 4px 12px rgba(0,0,0,0.06);
}

/* TRANSITION ANIMATIONS */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.25s ease-out;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(15px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-15px);
}

.text-link {
  border: none;
  background: none;
  color: #ff6767;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}

.tab-content-area {
  display: flex;
  flex-direction: column;
  gap: 30px;
}
</style>
