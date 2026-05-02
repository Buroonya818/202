<template>
  <section class="tracker-hub-container" :class="{ 'clearing-mode': isSecondRoundMode() }">
    <el-alert
      v-if="isSecondRoundMode()"
      title="征集志愿已开启"
      type="warning"
      description="当前申请页已切换为征集志愿模式。征集志愿阶段仅允许提交 1 个项目，请及时处理现有记录。"
      show-icon
      :closable="false"
      class="phase-banner"
    />

    <section class="page-title">
      <h2>我的申请</h2>
      <p>统一查看收藏、申请、面试和录取进度，并根据当前模式处理后续动作。</p>
    </section>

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
      <div v-if="activeTab === 'tracker'" key="tracker" class="tab-content-area">
        <section class="overview-grid">
          <div class="stat-card soft-peach">
            <h3>申请位占用</h3>
            <div class="stat-number">{{ applicationUsage }}</div>
            <p>{{ remainingText }}</p>
          </div>

          <div class="stat-card soft-blue">
            <h3>待回覆面试</h3>
            <div class="stat-number">{{ interviewCount }}</div>
            <p>{{ interviewCount }} 个邀请等待你的处理</p>
          </div>

          <div class="stat-card soft-purple">
            <h3>待处理录取</h3>
            <div class="stat-number">{{ waitingCount }}</div>
            <p>请在截止前确认或放弃录取</p>
          </div>

          <div class="activity-card">
            <h3>申请概览</h3>
            <div class="activity-body">
              <p><strong>待审核：</strong> {{ submittedCount }}</p>
              <p><strong>待面试：</strong> {{ interviewCount }}</p>
              <p><strong>待确认 Offer：</strong> {{ waitingCount }}</p>
              <p><strong>已接受：</strong> {{ acceptedCount }}</p>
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
            <button class="secondary-btn" @click="withdrawAll">Withdraw All Pending</button>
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
              <span class="status" :class="phaseClass(applicationPhase(application))">{{ applicationDisplayText(application) }}</span>
              <div class="action-group">
                <button class="text-btn" @click="openProject(application.projectCode)">Project</button>
                <button class="text-btn" @click="respondOrView(application)">View</button>
                <button v-if="canRespondInterview(application)" class="text-btn" @click="respondOrView(application)">Respond</button>
                <button v-if="canWithdraw(application)" class="text-btn danger-btn" @click="withdrawOne(application.applicationId)">Withdraw</button>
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

            <div v-if="recentUpdates.length" class="update-list">
              <div v-for="item in recentUpdates" :key="item.id || `${item.title}-${item.createdAt}`" class="update-item">
                <div class="update-dot" :class="messageDot(item.category)"></div>
                <div>
                  <h4>{{ item.title }}</h4>
                  <p>{{ item.content }}</p>
                </div>
              </div>
            </div>

            <div v-else class="empty-updates">
              暂无最近动态。
            </div>
          </div>
        </section>
      </div>

      <StudentFavoritesView v-else-if="activeTab === 'favorites'" key="favorites" class="tab-content-area" />
      <StudentOfferView v-else-if="activeTab === 'offer'" key="offer" class="tab-content-area" />
    </transition>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useStudentApplications } from '@/composables/useStudentApplications'
import { useStudentMessages } from '@/composables/useStudentMessages'

import StudentFavoritesView from '@/views/module3/student/StudentFavoritesView.vue'
import StudentOfferView from './StudentOfferView.vue'

const router = useRouter()
const {
  applicationsData,
  fetchApplications,
  text,
  applicationPhase,
  phaseText,
  applicationDisplayText,
  withdrawnDisplayDescription,
  phaseClass,
  formatDateTime,
  canWithdraw,
  canRespondInterview,
  isSecondRoundMode,
  hasAcceptedOffer,
  applicationSlotLimit,
  remainingSlots
} = useStudentApplications()
const { messagesData, fetchMessages } = useStudentMessages()

const dashboard = computed(() => ({
  ...applicationsData.value,
  messages: messagesData.value.messages || []
}))

const activeTab = ref('tracker')

async function fetchDashboard() {
  await Promise.all([fetchApplications(), fetchMessages()])
}

const filteredApplications = computed(() => {
  const list = [...(dashboard.value.applications || [])]
  list.sort((a, b) => new Date(b.applyTime || 0) - new Date(a.applyTime || 0))
  return list
})

const interviewCount = computed(() => (dashboard.value.applications || []).filter((item) => applicationPhase(item) === 'INTERVIEW_INVITED').length)
const waitingCount = computed(() => (dashboard.value.applications || []).filter((item) => applicationPhase(item) === 'OFFER_SENT').length)
const submittedCount = computed(() => (dashboard.value.applications || []).filter((item) => applicationPhase(item) === 'SUBMITTED').length)
const acceptedCount = computed(() => (dashboard.value.applications || []).filter((item) => applicationPhase(item) === 'ACCEPTED').length)
const recentUpdates = computed(() => (dashboard.value.messages || []).slice(0, 5))

const applicationUsage = computed(() => {
  const active = Number(dashboard.value.summary?.activeApplicationCount || 0)
  if (hasAcceptedOffer()) return 'LOCKED'
  return `${active} / ${applicationSlotLimit()}`
})

const remainingText = computed(() => {
  if (hasAcceptedOffer()) {
    return '你已接受录取，新的申请入口已锁定。'
  }
  if (isSecondRoundMode()) {
    return `征集志愿阶段剩余 ${remainingSlots()} 个名额。`
  }
  return `普通轮次剩余 ${remainingSlots()} 个申请位。`
})

function applicationDetail(application) {
  const phase = applicationPhase(application)
  if (phase === 'INTERVIEW_INVITED') return 'Interview invitation received'
  if (phase === 'INTERVIEW_CONFIRMED') return `Interview confirmed: ${formatDateTime(application.selectedInterviewSlot)}`
  if (phase === 'INTERVIEW_DECLINED') return 'Interview invitation declined'
  if (phase === 'OFFER_SENT') return `Offer expires ${formatDateTime(application.offerExpireAt)}`
  if (phase === 'WITHDRAWN') return withdrawnDisplayDescription(application)
  return `Application ID: ${application.applicationId}`
}

function messageDot(category) {
  if (category === 'APPLICATION_WITHDRAWN' || category === 'OFFER_REJECTED' || category === 'APPLICATION_REJECTED') return 'red'
  if (category === 'INTERVIEW_INVITED' || category === 'INTERVIEW_ACCEPTED') return 'blue'
  if (category === 'OFFER_ISSUED' || category === 'OFFER_ACCEPTED') return 'purple'
  return 'blue'
}

function openProject(projectCode) {
  router.push({ name: 'student-project-detail', params: { projectCode } })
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
  activeTab.value = 'offer'
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../../../website_template/student_web/my-applications.css"></style>
<style scoped>
.tracker-hub-container {
  display: flex;
  flex-direction: column;
}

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
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}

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

.phase-banner {
  margin-bottom: 24px;
  border-radius: 16px;
}

.empty-updates {
  color: #7d8198;
  padding: 8px 0;
}

.clearing-mode .primary-btn {
  background: #f57c00;
}

.clearing-mode .secondary-btn {
  background: #fff8e1;
  color: #f57c00;
}

.clearing-mode .tab-btn.active {
  color: #f57c00;
}

.clearing-mode .text-btn,
.clearing-mode .text-link {
  color: #f57c00;
}

.clearing-mode .activity-card {
  background: #4e342e;
}
</style>
