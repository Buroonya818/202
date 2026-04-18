<template>
  <section class="page-wrap">
    <section class="hero-panel">
      <div class="hero-text">
        <p class="eyebrow">Teacher Dashboard</p>
        <h2>{{ dashboard.teacher?.name || '教师工作台' }}</h2>
        <p class="muted">
          {{ dashboard.teacher?.department || 'Department unavailable' }}
          <span v-if="dashboard.teacher?.email"> · {{ dashboard.teacher?.email }}</span>
        </p>
      </div>

      <div class="hero-actions">
        <el-button plain @click="router.push('/teacher/applications')">Review applicants</el-button>
        <el-button plain @click="router.push('/teacher/projects')">Manage projects</el-button>
        <el-button plain @click="router.push('/teacher/settings')">Settings</el-button>
      </div>
    </section>

    <section class="metric-grid">
      <article class="metric-card">
        <span>活跃项目数</span>
        <strong>{{ dashboard.projects?.length || 0 }}</strong>
      </article>

      <article class="metric-card">
        <span>待处理申请</span>
        <strong>{{ pendingApplications }}</strong>
      </article>

      <article class="metric-card">
        <span>已发 Offer</span>
        <strong>{{ dashboard.summary?.totalOffers || 0 }}</strong>
      </article>

      <article class="metric-card">
        <span>已录取学生</span>
        <strong>{{ dashboard.summary?.totalAccepted || 0 }}</strong>
      </article>
    </section>

    <section class="content-grid">
      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>全局最近动态</h3>
            <p>这里聚合了新申请、项目缺额和待跟进事项。</p>
          </div>
          <el-button text @click="router.push('/teacher/applications')">查看申请中心</el-button>
        </div>

        <div class="timeline-list">
          <div v-for="(item, index) in timelineItems" :key="index" class="timeline-item">
            <div class="timeline-dot" :class="item.kind"></div>
            <div class="timeline-card">
              <div class="timeline-top">
                <strong>{{ item.title }}</strong>
                <span>{{ item.time }}</span>
              </div>
              <p>{{ item.description }}</p>
              <div class="timeline-actions">
                <el-button size="small" plain @click="router.push(item.actionPath)">
                  {{ item.actionLabel }}
                </el-button>
              </div>
            </div>
          </div>

          <div v-if="!timelineItems.length" class="empty-lite">
            当前暂无动态。
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>今日日程</h3>
            <p>展示当天面试与已确认安排。</p>
          </div>
        </div>

        <div class="agenda-list">
          <div v-for="(agenda, index) in agendaItems" :key="index" class="agenda-card">
            <div class="agenda-top">
              <strong>{{ agenda.time }}</strong>
              <span>{{ agenda.mode }}</span>
            </div>

            <div class="agenda-body">
              <strong>{{ agenda.student }}</strong>
              <p>{{ agenda.project }}</p>

              <el-button
                v-if="agenda.link"
                size="small"
                plain
                @click="openAgendaLink(agenda.link)"
              >
                查看会议链接
              </el-button>

              <p v-else class="location-copy">{{ agenda.location }}</p>
            </div>
          </div>

          <div v-if="!agendaItems.length" class="empty-lite">
            今天暂无已排定事项。
          </div>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
    import { computed, onMounted, ref } from 'vue'
    import { useRouter } from 'vue-router'
    import api from '@/lib/api'
    import { teacherDemoDashboard } from '@/mock/teacherDemoData'

    const router = useRouter()
    const dashboard = ref({})
    const DEMO_MODE = true

    const pendingApplications = computed(() =>
      (dashboard.value.applications || []).filter((item) => item.status === 'PENDING').length
    )

    const timelineItems = computed(() => {
      const items = []
      const applications = dashboard.value.applications || []
      const projects = dashboard.value.projects || []

      const pendingList = applications.filter((item) => item.status === 'PENDING')
      if (pendingList.length) {
        const first = pendingList[0]
        items.push({
          kind: 'apply',
          title: `${first.student?.name || '匿名同学'} 等 ${pendingList.length} 名学生提交了申请`,
          description: first.projectTitle || first.projectCode || '申请记录',
          time: formatDate(first.applyTime),
          actionPath: '/teacher/applications',
          actionLabel: '查看申请'
        })
      }

      const vacancyProject = projects.find(
        (project) => Number(project.currentMembers || 0) < Number(project.capacity || 0)
      )
      if (vacancyProject) {
        items.push({
          kind: 'project',
          title: `${vacancyProject.title} 仍有空缺名额`,
          description: `当前成员 ${vacancyProject.currentMembers || 0}/${vacancyProject.capacity || 0}，可继续关注候选人或二轮管理。`,
          time: '项目状态',
          actionPath: '/teacher/projects',
          actionLabel: '查看项目'
        })
      }

      if (applications.some((item) => item.status === 'WAITLIST')) {
        items.push({
          kind: 'follow',
          title: '候补名单中仍有可继续跟进的申请',
          description: '建议在 Application 中统一查看候补学生状态，并决定是否继续安排面试或发出 Offer。',
          time: '提醒',
          actionPath: '/teacher/applications',
          actionLabel: '继续处理'
        })
      }

      return items.slice(0, 5)
    })

    const agendaItems = computed(() => {
      const acceptedInterviews = (dashboard.value.applications || [])
        .filter((item) => item.interviewAccepted === true && item.selectedInterviewSlot)
        .slice(0, 5)

      return acceptedInterviews.map((item, index) => ({
        time: String(item.selectedInterviewSlot),
        mode: index % 2 === 0 ? '线上' : '线下',
        student: item.student?.name || '匿名同学',
        project: item.projectTitle || item.projectCode || '未命名项目',
        link: index % 2 === 0 ? 'https://meeting.example.com/demo-room' : '',
        location: index % 2 === 0 ? '' : 'SA 楼 348 办公室'
      }))
    })

    function formatDate(value) {
      if (!value) return '刚刚'
      try {
        return new Date(String(value).replace(' ', 'T')).toLocaleString()
      } catch {
        return String(value)
      }
    }

    function openAgendaLink(link) {
      window.open(link, '_blank')
    }

    async function fetchDashboard() {
      try {
        if (DEMO_MODE) {
          dashboard.value = JSON.parse(JSON.stringify(teacherDemoDashboard))
          return
        }

        const response = await api.get('/flow/teacher/dashboard')
        const data = response.data?.data || {}
        dashboard.value = data?.applications?.length ? data : JSON.parse(JSON.stringify(teacherDemoDashboard))
      } catch {
        dashboard.value = JSON.parse(JSON.stringify(teacherDemoDashboard))
      }
    }

    onMounted(fetchDashboard)
</script>

<style scoped>
.page-wrap {
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --surface-muted: #f1ebe1;
  --border: #e6ddd0;
  --border-strong: #d9cdbd;

  --text-main: #2f312f;
  --text-strong: #2a2a28;
  --text-muted: #736b61;
  --text-soft: #988d7f;

  --primary: #7a6856;
  --primary-soft: #efe5d8;

  --shadow-soft: 0 10px 30px rgba(60, 46, 32, 0.06);

  display: grid;
  gap: 18px;
  background: transparent;
}

.hero-panel,
.metric-card,
.panel {
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
  padding: 22px;
  box-shadow: var(--shadow-soft);
}

.hero-panel {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--text-soft);
  font-weight: 700;
}

h2,
h3,
p {
  margin: 0;
}

.hero-text h2,
.panel-head h3 {
  color: var(--text-strong);
}

.muted {
  color: var(--text-muted);
  margin-top: 8px;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.metric-card {
  display: grid;
  gap: 10px;
}

.metric-card span {
  color: var(--text-muted);
  font-weight: 700;
}

.metric-card strong {
  font-size: 30px;
  color: var(--text-strong);
}

.content-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 18px;
}

.panel {
  display: grid;
  gap: 18px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: flex-start;
  border-bottom: 1px solid var(--border);
  padding-bottom: 12px;
}

.panel-head p {
  color: var(--text-muted);
  margin-top: 6px;
}

.timeline-list,
.agenda-list {
  display: grid;
  gap: 14px;
}

.timeline-item {
  display: grid;
  grid-template-columns: 14px 1fr;
  gap: 14px;
}

.timeline-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  margin-top: 9px;
}

.timeline-dot.apply {
  background: var(--primary);
}

.timeline-dot.project {
  background: #8f7b66;
}

.timeline-dot.follow {
  background: #ad9983;
}

.timeline-card,
.agenda-card {
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface);
  padding: 16px;
}

.timeline-top,
.agenda-top {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: flex-start;
  margin-bottom: 10px;
}

.timeline-top strong,
.agenda-top strong,
.agenda-body strong {
  color: var(--text-strong);
}

.timeline-top span,
.agenda-top span {
  color: var(--text-soft);
  font-size: 13px;
  white-space: nowrap;
}

.timeline-card p,
.agenda-body p {
  color: var(--text-muted);
  line-height: 1.7;
}

.timeline-actions {
  margin-top: 12px;
}

.agenda-body {
  display: grid;
  gap: 8px;
}

.location-copy {
  font-size: 14px;
}

.empty-lite {
  border: 1px dashed var(--border-strong);
  border-radius: 18px;
  padding: 24px 16px;
  text-align: center;
  background: var(--surface-soft);
  color: var(--text-soft);
}

@media (max-width: 1100px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .content-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .hero-panel,
  .panel-head,
  .timeline-top,
  .agenda-top {
    flex-direction: column;
    align-items: flex-start;
  }

  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>