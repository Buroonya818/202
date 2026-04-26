<template>
  <section>
    <section class="page-title">
      <h2>个性化主页</h2>
      <p>快速查看申请状态、消息和我的资料。</p>
    </section>

    <section class="overview-grid three-widgets">
      <div class="panel application-panel">
        <div class="panel-header">
          <h3>我的申请</h3>
          <button class="text-link" @click="router.push('/student/tracker')">查看全部</button>
        </div>
        <div class="table-like-list">
          <div class="table-head">
            <span>项目</span>
            <span>状态</span>
            <span>操作</span>
          </div>
          <div v-for="application in (dashboard.applications || []).slice(0, 5)" :key="application.applicationId" class="table-row">
            <div>
              <h4>{{ text(application.projectTitle) }}</h4>
              <p>{{ applicationHint(application) }}</p>
            </div>
            <span class="status" :class="phaseClass(applicationPhase(application))">{{ phaseText(applicationPhase(application)) }}</span>
            <button class="text-btn" @click="router.push('/student/tracker')">查看</button>
          </div>
        </div>
      </div>

      <div class="panel action-panel">
        <div class="panel-header">
          <h3>消息</h3>
          <button class="text-link" @click="openNotifications">通知中心</button>
        </div>
        <div class="action-list">
          <div v-for="message in (dashboard.messages || []).slice(0, 5)" :key="`${message.title}-${message.createdAt}`" class="action-item">
            <h4>{{ message.title }}</h4>
            <p>{{ message.content }}</p>
          </div>
          <div v-if="!(dashboard.messages || []).length" class="action-item">
            <h4>暂无消息</h4>
            <p>当前没有新的评论或流程通知。</p>
          </div>
        </div>
      </div>

      <div class="panel saved-panel">
        <div class="panel-header">
          <h3>我</h3>
          <button class="text-link" @click="router.push('/student/profile')">更改</button>
        </div>
        <div class="activity-body">
          <p><strong>姓名：</strong> {{ text(dashboard.student?.name) || '-' }}</p>
          <p><strong>学号：</strong> {{ dashboard.student?.studentNo || '-' }}</p>
          <p><strong>电子邮件：</strong> {{ dashboard.student?.email || '-' }}</p>
          <p><strong>电话：</strong> {{ dashboard.student?.phone || '-' }}</p>
          <p><strong>资料完成度：</strong> {{ completionPercent() }}%</p>
        </div>
        <button class="primary-btn" @click="router.push('/student/profile')">更新我的信息</button>
      </div>
    </section>

    <section class="bottom-grid">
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
            </div>
            <div class="tag-row">
              <span v-for="tag in projectTags(project)" :key="tag">{{ tag }}</span>
            </div>
            <div class="project-bottom">
              <span>截止日期：{{ formatDate(project.createdAt) }}</span>
              <button class="secondary-btn" @click="router.push({ name: 'student-project-detail', params: { projectCode: project.projectCode } })">查看详情</button>
            </div>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useStudentOverview } from '@/composables/useStudentOverview'
import { useFlowNotifications } from '@/composables/useFlowNotifications'

const router = useRouter()
const {
  overview: dashboard,
  fetchOverview: fetchDashboard,
  text,
  teacherLine,
  applicationPhase,
  phaseText,
  phaseClass,
  formatDateTime,
  formatDate,
  completionPercent
} = useStudentOverview()
const { fetchStudentNotifications } = useFlowNotifications()

const featuredProjects = computed(() => dashboard.value.featuredProjects || [])

function projectTags(project) {
  return (project.tags || []).slice(0, 3).length ? (project.tags || []).slice(0, 3) : (project.requiredSkills || []).slice(0, 3)
}

function applicationHint(application) {
  const phase = applicationPhase(application)
  if (phase === 'INTERVIEW_INVITED') return 'Interview invitation received'
  if (phase === 'INTERVIEW_CONFIRMED') return `Interview confirmed: ${formatDateTime(application.selectedInterviewSlot)}`
  if (phase === 'INTERVIEW_DECLINED') return 'Interview invitation declined'
  if (phase === 'OFFER_SENT') return `Offer expires: ${formatDateTime(application.offerExpireAt)}`
  if (application.interviewSlots?.length && application.interviewAccepted == null) return '已收到面试邀请'
  if (application.offerExpireAt) return `录取截止：${formatDateTime(application.offerExpireAt)}`
  return `提交时间：${formatDateTime(application.applyTime)}`
}

async function openNotifications() {
  await fetchStudentNotifications()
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

.three-widgets {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

@media (max-width: 1100px) {
  .three-widgets {
    grid-template-columns: 1fr;
  }
}
</style>
