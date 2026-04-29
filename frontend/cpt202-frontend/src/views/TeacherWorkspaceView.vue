<template>
  <section class="teacher-workspace">
    <header class="workspace-hero">
      <div class="hero-copy">
        <span class="eyebrow">Teacher Workspace</span>
        <h2>Project Control Room</h2>
        <p>Review project rosters, exit requests, closure tasks, artifacts, and final evaluation status from one project-led view.</p>
      </div>
      <button type="button" class="icon-button refresh-button" :disabled="loading" aria-label="Refresh workspace" @click="fetchWorkspace">
        <el-icon><Refresh /></el-icon>
      </button>
    </header>

    <div class="summary-row">
      <article class="metric-card tone-purple">
        <span>Projects</span>
        <strong>{{ summary.projectCount || 0 }}</strong>
        <small>Attached to your workspace</small>
      </article>
      <article class="metric-card tone-peach">
        <span>Pending Exits</span>
        <strong>{{ summary.pendingTerminationCount || 0 }}</strong>
        <small>Need a supervisor decision</small>
      </article>
      <article class="metric-card tone-blue">
        <span>Evaluation Open</span>
        <strong>{{ summary.evaluationOpenCount || 0 }}</strong>
        <small>Projects collecting final reviews</small>
      </article>
      <article class="metric-card tone-sage">
        <span>Completed</span>
        <strong>{{ summary.completedProjectCount || 0 }}</strong>
        <small>Closed project records</small>
      </article>
    </div>

    <div v-if="loading" class="state-card">Loading workspace...</div>
    <div v-else-if="!projects.length" class="state-card">
      <span class="eyebrow">No Projects</span>
      <h3>No project is currently attached to your teacher workspace.</h3>
    </div>

    <div v-else class="project-grid">
      <article
        v-for="project in projects"
        :key="project.projectCode"
        class="project-card"
        :class="{ completed: project.completed, attention: project.pendingTerminationCount }"
      >
        <div v-if="project.completed" class="stamp-overlay">
          <span>Completed</span>
        </div>

        <div class="card-head">
          <div>
            <span class="eyebrow">{{ project.projectCode }}</span>
            <h3>{{ project.title }}</h3>
          </div>
          <span class="status-pill" :class="statusClass(project.closureStatus)">
            {{ project.closureStatus || 'Open' }}
          </span>
        </div>

        <div class="project-brief">
          <div class="brief-item">
            <span>Members</span>
            <strong>{{ project.currentMembers || 0 }} / {{ project.capacity || 0 }}</strong>
          </div>
          <div class="brief-item" :class="{ hot: project.pendingTerminationCount }">
            <span>Exit Requests</span>
            <strong>{{ project.pendingTerminationCount || 0 }}</strong>
          </div>
          <div class="brief-item">
            <span>Status</span>
            <strong>{{ project.projectStatus || 'Available' }}</strong>
          </div>
        </div>

        <div class="member-meter">
          <div class="meter-top">
            <span>Roster capacity</span>
            <strong>{{ memberPercent(project) }}%</strong>
          </div>
          <div class="meter-bar">
            <span :style="{ width: memberPercent(project) + '%' }"></span>
          </div>
        </div>

        <div v-if="project.pendingTerminationCount" class="action-note">
          <strong>Action Required</strong>
          <p>{{ project.pendingTerminationCount }} student exit request needs review.</p>
        </div>

        <div class="card-foot">
          <span>{{ project.completed ? 'Read-only archive' : project.evaluationOpen ? 'Evaluation is open' : 'Active project workspace' }}</span>
          <button type="button" class="primary-btn" @click="openProject(project)">
            Manage Project
          </button>
        </div>
      </article>
    </div>

    <section v-if="pendingMembers.length" class="review-panel">
      <div class="panel-heading">
        <span class="eyebrow">Action Required</span>
        <h3>Pending Exit Requests</h3>
      </div>
      <div class="pending-list">
        <div v-for="member in pendingMembers" :key="member.memberId" class="pending-row">
          <div class="avatar-mark">{{ memberInitial(member) }}</div>
          <div>
            <strong>{{ member.studentName }}</strong>
            <span>{{ member.projectTitle }}</span>
          </div>
          <button type="button" class="secondary-btn" @click="openMemberProject(member)">
            Review
          </button>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const router = useRouter()
const loading = ref(false)
const workspace = ref({})

const summary = computed(() => workspace.value.summary || {})
const projects = computed(() => workspace.value.projects || [])
const pendingMembers = computed(() =>
  (workspace.value.activeMembers || []).filter((member) => member.status === 'PENDING_TERMINATION')
)

async function fetchWorkspace() {
  loading.value = true
  try {
    const response = await api.get('/flow/teacher/workspace')
    workspace.value = response.data?.data || {}
  } catch (error) {
    workspace.value = {}
    ElMessage.error(error.response?.data?.message || 'Failed to load workspace.')
  } finally {
    loading.value = false
  }
}

function statusClass(status = '') {
  return String(status || 'OPEN').toLowerCase().replaceAll('_', '-')
}

function memberPercent(project) {
  const capacity = Number(project.capacity || 0)
  if (!capacity) return 0
  return Math.min(100, Math.round((Number(project.currentMembers || 0) / capacity) * 100))
}

function memberInitial(member) {
  return String(member.studentName || 'S').trim().slice(0, 1).toUpperCase()
}

function openProject(project) {
  router.push(`/teacher/workspace/projects/${project.projectCode}`)
}

function openMemberProject(member) {
  router.push(`/teacher/workspace/projects/${member.projectCode}`)
}

onMounted(fetchWorkspace)
</script>

<style scoped>
.teacher-workspace {
  --surface: #ffffff;
  --surface-soft: #fafafe;
  --border: #ebebf2;
  --border-strong: #dedfeb;
  --text: #1f2452;
  --heading: #23306b;
  --muted: #7d8198;
  --soft: #9a9db1;
  --coral: #ff6767;
  --coral-soft: #fff1f1;
  --blue: #4a78ff;
  --blue-soft: #eef4ff;
  --purple: #8d5cff;
  --purple-soft: #f4edff;
  --sage: #4f8a62;
  --sage-soft: #edf6ef;
  --warning: #e98a2f;
  --warning-soft: #fff3e8;
  --shadow: 0 14px 28px rgba(36, 49, 104, 0.06);
  display: grid;
  gap: 22px;
  color: var(--text);
}

.workspace-hero {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
  padding: 24px;
  border: 1px solid var(--border);
  border-radius: 22px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.96), rgba(238, 244, 255, 0.88)),
    repeating-linear-gradient(90deg, rgba(74, 120, 255, 0.06) 0 1px, transparent 1px 26px);
  box-shadow: var(--shadow);
}

.hero-copy,
.panel-heading {
  display: grid;
  gap: 8px;
  min-width: 0;
}

.eyebrow,
.metric-card span,
.brief-item span {
  color: var(--coral);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0;
  text-transform: uppercase;
}

.workspace-hero h2,
.project-card h3,
.review-panel h3,
.state-card h3 {
  margin: 0;
  color: var(--heading);
}

.workspace-hero h2 {
  font-size: 38px;
  line-height: 1.08;
  font-weight: 800;
}

.workspace-hero p,
.metric-card small,
.card-foot span,
.action-note p,
.pending-row span {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
}

.summary-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.metric-card,
.project-card,
.review-panel,
.state-card,
.brief-item,
.action-note {
  border: 1px solid var(--border);
  background: var(--surface);
  border-radius: 22px;
}

.metric-card {
  display: grid;
  gap: 10px;
  min-height: 122px;
  padding: 20px;
}

.metric-card strong {
  color: var(--heading);
  font-size: 34px;
  line-height: 1;
}

.metric-card.tone-purple {
  background: var(--purple-soft);
}

.metric-card.tone-peach {
  background: #fff1ea;
}

.metric-card.tone-blue {
  background: var(--blue-soft);
}

.metric-card.tone-sage {
  background: var(--sage-soft);
}

.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(310px, 1fr));
  gap: 18px;
}

.project-card {
  position: relative;
  overflow: hidden;
  min-height: 330px;
  padding: 22px;
  display: grid;
  gap: 18px;
  box-shadow: var(--shadow);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(252, 252, 255, 0.98)),
    repeating-linear-gradient(0deg, rgba(235, 235, 242, 0.62) 0 1px, transparent 1px 34px);
}

.project-card.attention {
  border-color: #ffd4d4;
  background:
    linear-gradient(180deg, #fff8f8 0%, #ffffff 100%),
    repeating-linear-gradient(0deg, rgba(255, 103, 103, 0.1) 0 1px, transparent 1px 34px);
}

.project-card.completed {
  border-color: #cfe2d5;
}

.card-head,
.card-foot,
.meter-top,
.pending-row {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: flex-start;
}

.card-head h3 {
  margin-top: 8px;
  font-size: 21px;
  line-height: 1.3;
}

.status-pill {
  flex: 0 0 auto;
  border-radius: 999px;
  padding: 8px 12px;
  color: var(--blue);
  background: var(--blue-soft);
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

.status-pill.completed {
  color: var(--sage);
  background: var(--sage-soft);
}

.status-pill.evaluation-open {
  color: var(--warning);
  background: var(--warning-soft);
}

.project-brief {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.brief-item {
  display: grid;
  gap: 8px;
  padding: 12px;
  background: var(--surface-soft);
}

.brief-item strong {
  color: var(--heading);
  font-size: 16px;
  overflow-wrap: anywhere;
}

.brief-item.hot {
  background: var(--coral-soft);
  border-color: #ffd4d4;
}

.member-meter {
  display: grid;
  gap: 8px;
}

.meter-top {
  color: var(--muted);
  font-size: 13px;
  font-weight: 800;
}

.meter-bar {
  height: 9px;
  border-radius: 999px;
  background: #ececf3;
  overflow: hidden;
}

.meter-bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--blue), var(--coral));
}

.action-note {
  padding: 14px;
  border-left: 5px solid var(--coral);
  background: var(--coral-soft);
}

.action-note strong {
  display: block;
  color: var(--heading);
  margin-bottom: 4px;
}

.card-foot {
  align-items: center;
  margin-top: auto;
}

.primary-btn,
.secondary-btn,
.icon-button {
  border: 1px solid transparent;
  border-radius: 12px;
  padding: 10px 16px;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: transform 0.18s ease, background 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}

.primary-btn:hover,
.secondary-btn:hover,
.icon-button:hover {
  transform: translateY(-1px);
}

.primary-btn {
  background: var(--coral);
  color: #ffffff;
  box-shadow: 0 10px 22px rgba(255, 103, 103, 0.18);
}

.secondary-btn,
.icon-button {
  background: var(--coral-soft);
  color: var(--coral);
  border-color: #ffd4d4;
}

.review-panel {
  padding: 22px;
  display: grid;
  gap: 14px;
  box-shadow: var(--shadow);
  background:
    linear-gradient(180deg, #fff8f8 0%, #ffffff 100%),
    repeating-linear-gradient(90deg, rgba(255, 103, 103, 0.08) 0 1px, transparent 1px 28px);
}

.pending-list {
  display: grid;
  gap: 10px;
}

.pending-row {
  align-items: center;
  padding: 12px;
  border: 1px solid var(--border);
  border-radius: 18px;
  background: var(--surface);
}

.pending-row div:nth-child(2) {
  flex: 1;
  display: grid;
  gap: 3px;
}

.pending-row strong {
  color: var(--heading);
}

.avatar-mark {
  width: 42px;
  height: 42px;
  flex: 0 0 auto;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--coral-soft);
  color: var(--coral);
  font-weight: 900;
}

.state-card {
  display: grid;
  gap: 10px;
  padding: 28px;
  border-style: dashed;
}

.stamp-overlay {
  position: absolute;
  right: 18px;
  bottom: 16px;
  z-index: 0;
  pointer-events: none;
  opacity: 0.14;
  transform: rotate(-12deg);
}

.stamp-overlay span {
  display: block;
  border: 4px solid var(--sage);
  border-radius: 18px;
  padding: 9px 18px;
  color: var(--sage);
  font-size: 26px;
  font-weight: 900;
  text-transform: uppercase;
}

@media (max-width: 1080px) {
  .summary-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .workspace-hero,
  .card-foot,
  .pending-row {
    flex-direction: column;
    align-items: stretch;
  }

  .summary-row,
  .project-brief {
    grid-template-columns: 1fr;
  }

  .workspace-hero h2 {
    font-size: 30px;
  }
}
</style>
