<template>
  <section>
    <section class="page-title">
      <h2>学生总览</h2>
      <p>查看申请进度、探索项目并管理关键时间节点。</p>
    </section>

    <section class="overview-grid">
      <div class="stat-card soft-peach">
        <h3>可申请项目</h3>
        <div class="stat-number">{{ (dashboard.projects || []).length }}</div>
        <p>{{ newProjectText }}</p>
      </div>

      <div class="stat-card soft-blue">
        <h3>我的申请</h3>
        <div class="stat-number">{{ applicationUsage }}</div>
        <p>{{ remainingText }}</p>
      </div>

      <div class="stat-card soft-pink">
        <h3>面试邀请</h3>
        <div class="stat-number">{{ pendingInterviews.length }}</div>
        <p>{{ pendingInterviews.length ? '尽快处理面试回复' : '今天暂无面试事项' }}</p>
      </div>

      <div class="activity-card">
        <h3>申请状态</h3>
        <div class="activity-body">
          <p><strong>当前阶段：</strong> {{ currentPhase }}</p>
          <p><strong>资料完成度：</strong> {{ completionPercent() }}%</p>
          <p><strong>下一个截止时间：</strong> {{ nextDeadline }}</p>
          <p><strong>最新动态：</strong> {{ latestUpdate }}</p>
          <p><strong>推荐模式：</strong> {{ recommendationMode }}</p>
        </div>
        <button class="primary-btn" @click="router.push('/student/tracker')">查看全部动态</button>
      </div>
    </section>

    <section class="middle-grid">
      <div class="panel project-panel">
        <div class="panel-header">
          <h3>推荐项目</h3>
          <button class="text-link" @click="router.push('/student/hall')">查看全部</button>
        </div>

        <div class="project-list">
          <div v-for="project in featuredProjects" :key="project.projectCode" class="project-card">
            <div class="project-top">
              <div>
                <h4>{{ text(project.title) }}</h4>
                <p>{{ teacherLine(project.teacher) }}</p>
              </div>
              <button class="save-btn" :class="{ active: project.favorited }" @click="toggleFavorite(project)">
                <el-icon><component :is="project.favorited ? StarFilled : Star" /></el-icon>
              </button>
            </div>
            <div class="tag-row">
              <span v-for="tag in projectTags(project)" :key="tag">{{ tag }}</span>
            </div>
            <div class="project-bottom">
              <span>名额：{{ project.capacity ?? '-' }}</span>
              <button class="secondary-btn" @click="openApplyDialog(project)">
                {{ project.application ? '已申请' : '查看详情' }}
              </button>
            </div>
          </div>
        </div>
      </div>

      <div class="panel action-panel">
        <div class="panel-header">
          <h3>待办事项</h3>
          <span class="date-chip">今日</span>
        </div>

        <div class="action-list">
          <div v-for="item in upcomingActions" :key="item.title" class="action-item" :class="{ priority: item.priority }">
            <h4>{{ item.title }}</h4>
            <p>{{ item.description }}</p>
          </div>
        </div>

        <button class="link-btn" @click="router.push('/student/offer')">打开任务中心</button>
      </div>
    </section>

    <section v-if="dashboard.policy?.secondRoundEnabled" class="policy-banner">
      <strong>二轮征集已开启。</strong>
      未匹配学生现在只能查看已获批开放的缺额项目，并可继续通过支持页进入问答与审核流转。
    </section>

    <section class="bottom-grid">
      <div class="panel application-panel">
        <div class="panel-header">
          <h3>我的申请</h3>
          <button class="text-link" @click="router.push('/student/tracker')">管理</button>
        </div>

        <div class="table-like-list">
          <div class="table-head">
            <span>项目</span>
            <span>状态</span>
            <span>操作</span>
          </div>

          <div v-for="application in (dashboard.applications || []).slice(0, 3)" :key="application.applicationId" class="table-row">
            <div>
              <h4>{{ text(application.projectTitle) }}</h4>
              <p>{{ applicationHint(application) }}</p>
            </div>
            <span class="status" :class="statusClass(application.status)">{{ statusText(application.status) }}</span>
            <button class="text-btn" @click="router.push('/student/tracker')">查看</button>
          </div>
        </div>
      </div>

      <div class="panel saved-panel">
        <div class="panel-header">
          <h3>收藏项目</h3>
          <button class="text-link" @click="router.push('/student/favorites')">查看全部</button>
        </div>

        <div class="saved-list">
          <div v-for="project in savedProjects" :key="project.projectCode" class="saved-item">
            <div>
              <h4>{{ text(project.title) }}</h4>
              <p>{{ teacherLine(project.teacher) || '为你推荐' }}</p>
            </div>
            <button class="secondary-btn small-btn" @click="openApplyDialog(project)">
              {{ project.application ? '打开' : '申请' }}
            </button>
          </div>
        </div>
      </div>
    </section>

    <el-dialog v-model="applyDialogVisible" width="560px" title="提交项目申请">
      <div v-if="selectedProject" class="dialog-copy">
        <h3>{{ text(selectedProject.title) }}</h3>
        <p class="muted">{{ teacherLine(selectedProject.teacher) }}</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="选择简历">
          <el-select v-model="applicationForm.selectedResumeUrl" placeholder="请选择一份简历">
            <el-option v-for="resume in displayList(dashboard.student?.resumeLinks)" :key="resume" :label="resume" :value="resume" />
          </el-select>
        </el-form-item>
        <el-form-item label="申请理由">
          <el-input v-model="applicationForm.motivation" type="textarea" :rows="5" maxlength="800" show-word-limit />
        </el-form-item>
        <el-form-item>
          <el-switch v-model="applicationForm.groupLeaderRequest" active-text="申请组长候选人" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="applyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApplication">确认提交</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Star, StarFilled } from '@element-plus/icons-vue'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const router = useRouter()
const { dashboard, fetchDashboard, text, displayList, teacherLine, statusText, statusClass, formatDateTime, parseDateValue, completionPercent } =
  useStudentDashboard()

const applyDialogVisible = ref(false)
const submitting = ref(false)
const selectedProject = ref(null)
const applicationForm = reactive({
  selectedResumeUrl: '',
  motivation: '',
  groupLeaderRequest: false
})

const featuredProjects = computed(() => (dashboard.value.projects || []).slice(0, 3))
const savedProjects = computed(() => (dashboard.value.projects || []).filter((item) => item.favorited).slice(0, 3))
const pendingInterviews = computed(() =>
  (dashboard.value.applications || []).filter((item) => item.interviewSlots?.length && item.interviewAccepted == null)
)
const applicationUsage = computed(() => {
  const active = dashboard.value.summary?.activeApplicationCount || 0
  const total = active + (dashboard.value.summary?.remainingSlots || 0)
  return `${active} / ${total}`
})
const remainingText = computed(() => `剩余可申请名额 ${dashboard.value.summary?.remainingSlots || 0}`)
const newProjectText = computed(() => {
  const count = (dashboard.value.projects || []).length
  return count ? `当前列表中共有 ${count} 个项目` : '当前暂无可申请项目'
})
const currentPhase = computed(() => {
  if (dashboard.value.summary?.hasAcceptedOffer) return '已接受录取'
  if (pendingInterviews.value.length) return '待回复面试'
  if ((dashboard.value.summary?.activeApplicationCount || 0) > 0) return '志愿申请阶段'
  return '项目探索阶段'
})
const nextDeadline = computed(() => {
  const deadlines = (dashboard.value.applications || [])
    .map((item) => item.offerExpireAt || item.interviewSlots?.[0])
    .map((value) => parseDateValue(value))
    .filter(Boolean)
    .sort((a, b) => a - b)
  return deadlines[0] ? formatDateTime(deadlines[0]) : '暂无待处理截止时间'
})
const latestUpdate = computed(() => {
  if ((dashboard.value.applications || []).some((item) => item.status === 'PROVISIONAL_ACCEPTED')) return '收到录取通知'
  if (pendingInterviews.value.length) return '收到面试邀请'
  if ((dashboard.value.applications || []).length) return '申请已提交'
  return '资料已准备完成'
})
const recommendationMode = computed(() => {
  const policy = dashboard.value.policy?.recommendationPolicy || 'DEFAULT'
  if (policy === 'INTERDISCIPLINARY_HORIZON_BROADENING') return '优先展示缺额更多的项目'
  if (policy === 'TECHNICAL_DEEP_DIVE') return '优先展示技能匹配度更高的项目'
  return '优先展示最新项目'
})
const upcomingActions = computed(() => {
  const items = []
  if (pendingInterviews.value.length) {
    items.push({ title: '回复面试邀请', description: text(pendingInterviews.value[0].projectTitle), priority: true })
  }
  if (completionPercent() < 100) {
    items.push({ title: '完善个人资料', description: '仍缺少简历、简介或学术信息', priority: false })
  }
  const offer = (dashboard.value.applications || []).find((item) => item.status === 'PROVISIONAL_ACCEPTED')
  if (offer) {
    items.push({ title: '处理录取决定', description: `截止时间：${formatDateTime(offer.offerExpireAt)}`, priority: false })
  }
  if (!items.length) {
    items.push({ title: '浏览推荐项目', description: '查看最新开放的可申请机会', priority: false })
  }
  return items.slice(0, 4)
})

function projectTags(project) {
  return displayList(project.tags).slice(0, 3).length ? displayList(project.tags).slice(0, 3) : displayList(project.requiredSkills).slice(0, 3)
}

function applicationHint(application) {
  if (application.interviewSlots?.length && application.interviewAccepted == null) return '已收到面试邀请'
  if (application.offerExpireAt) return `录取截止：${formatDateTime(application.offerExpireAt)}`
  return `提交时间：${formatDateTime(application.applyTime)}`
}

function openApplyDialog(project) {
  if (project.application) {
    router.push('/student/tracker')
    return
  }
  selectedProject.value = project
  applicationForm.selectedResumeUrl = displayList(dashboard.value.student?.resumeLinks)[0] || ''
  applicationForm.motivation = ''
  applicationForm.groupLeaderRequest = false
  applyDialogVisible.value = true
}

async function toggleFavorite(project) {
  try {
    if (project.favorited) {
      const response = await api.delete(`/flow/student/favorites/${project.projectCode}`)
      ElMessage.success(response.data?.message || '已取消收藏。')
    } else {
      const response = await api.post(`/flow/student/favorites/${project.projectCode}`)
      ElMessage.success(response.data?.message || '已加入收藏。')
    }
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '收藏状态更新失败。')
  }
}

async function submitApplication() {
  if (!selectedProject.value) return
  submitting.value = true
  try {
    const response = await api.post('/flow/student/applications', {
      projectCode: selectedProject.value.projectCode,
      selectedResumeUrl: applicationForm.selectedResumeUrl,
      motivation: applicationForm.motivation,
      groupLeaderRequest: applicationForm.groupLeaderRequest
    })
    ElMessage.success(response.data?.message || '申请已提交。')
    applyDialogVisible.value = false
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '申请提交失败。')
  } finally {
    submitting.value = false
  }
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../website_template/student_web/index.css"></style>
<style scoped>
.text-link {
  border: none;
  background: none;
  color: #ff6767;
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}

.dialog-copy {
  margin-bottom: 16px;
}

.muted {
  color: #8a8da5;
}

.policy-banner {
  margin-bottom: 22px;
  padding: 18px 20px;
  border-radius: 18px;
  background: #fff7ef;
  color: #8e5a34;
  line-height: 1.7;
}

.save-btn.active {
  background: #fff1f1;
  color: #ff6767;
}
</style>
