<template>
  <section class="teacher-workspace workspace-teacher">
    <header class="workspace-hero">
      <div class="hero-copy">
        <span class="eyebrow">Teacher Workspace</span>
        <h2>Project Control Room</h2>
        <p>Supervise closure, artifacts, exit decisions, and final evaluations across your active projects.</p>
      </div>
      <button type="button" class="icon-button refresh-button" :disabled="loading" aria-label="Refresh workspace" @click="fetchWorkspace">
        <el-icon><Refresh /></el-icon>
      </button>
    </header>

    <div class="summary-row">
      <article class="metric-card" data-tone="project">
        <span>Projects</span>
        <strong>{{ summary.projectCount || 0 }}</strong>
        <small>Attached to your workspace</small>
      </article>
      <article class="metric-card" data-tone="exit">
        <span>Pending Exits</span>
        <strong>{{ summary.pendingTerminationCount || 0 }}</strong>
        <small>Need a supervisor decision</small>
      </article>
      <article class="metric-card" data-tone="round">
        <span>Evaluation Open</span>
        <strong>{{ summary.evaluationOpenCount || 0 }}</strong>
        <small>Projects collecting final reviews</small>
      </article>
      <article class="metric-card" data-tone="complete">
        <span>Completed</span>
        <strong>{{ summary.completedProjectCount || 0 }}</strong>
        <small>Closed project records</small>
      </article>
    </div>

    <div v-if="loading" class="empty-state state-panel">Loading workspace...</div>
    <div v-else-if="!projects.length" class="empty-state state-panel">
      No project is currently attached to your teacher workspace.
    </div>

    <div v-else class="project-grid workspace-card-grid">
      <article v-for="project in projects" :key="project.projectCode" class="project-card workspace-record">
        <div v-if="project.completed" class="watermark">COMPLETED</div>
        <div v-else-if="project.evaluationOpen" class="watermark muted">EVALUATION</div>

        <div class="card-head">
          <div>
            <span class="record-kicker">{{ project.projectCode }}</span>
            <h3>{{ project.title }}</h3>
          </div>
          <span class="status-pill" :class="statusClass(project.closureStatus)">
            {{ project.closureStatus || 'OPEN' }}
          </span>
        </div>

        <div class="member-meter">
          <div class="meter-top">
            <span>{{ project.currentMembers || 0 }} / {{ project.capacity || 0 }} members</span>
            <span v-if="project.pendingTerminationCount" class="warning-text">
              {{ project.pendingTerminationCount }} pending exit
            </span>
          </div>
          <div class="meter-bar">
            <span :style="{ width: memberPercent(project) + '%' }"></span>
          </div>
        </div>

        <div class="card-foot">
          <span>{{ project.projectStatus || 'AVAILABLE' }}</span>
          <button type="button" class="primary-btn" @click="openProject(project)">
            Manage Project
          </button>
        </div>
      </article>
    </div>

    <section v-if="pendingMembers.length" class="pending-panel review-strip">
      <div class="panel-heading">
        <span class="eyebrow">Action Required</span>
        <h3>Pending Exit Requests</h3>
      </div>
      <div class="pending-list">
        <div v-for="member in pendingMembers" :key="member.memberId" class="pending-row">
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
  --surface: #fffdf9;
  --surface-soft: #f8f1e8;
  --surface-quiet: #fcf8f2;
  --border: #e6dac9;
  --border-strong: #d7c6b1;
  --text: #19243e;
  --muted: #70766f;
  --soft-text: #9a8876;
  --primary: #263f66;
  --primary-hover: #1f3456;
  --accent: #d75d43;
  --success: #2f7d62;
  --warning: #a66715;
  --shadow: 0 16px 34px rgba(64, 46, 31, 0.08);
  display: grid;
  gap: 18px;
  color: var(--text);
}

.workspace-hero {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: flex-start;
  padding: 22px;
  border: 1px solid var(--border);
  border-left: 6px solid var(--accent);
  border-radius: 8px;
  background:
    linear-gradient(135deg, rgba(255, 253, 249, 0.96), rgba(248, 241, 232, 0.9)),
    repeating-linear-gradient(90deg, rgba(38, 63, 102, 0.04) 0 1px, transparent 1px 24px);
  box-shadow: var(--shadow);
}

.hero-copy,
.panel-heading {
  display: grid;
  gap: 7px;
  min-width: 0;
}

.eyebrow,
.record-kicker {
  color: var(--accent);
  font-size: 12px;
  font-weight: 900;
  letter-spacing: 0;
  text-transform: uppercase;
}

.workspace-hero h2,
.project-card h3,
.pending-panel h3 {
  margin: 0;
  color: var(--text);
}

.workspace-hero h2 {
  font-size: 30px;
  line-height: 1.1;
  font-weight: 800;
}

.workspace-hero p {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
}

.summary-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.metric-card,
.project-card,
.pending-panel,
.empty-state {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
}

.metric-card {
  position: relative;
  padding: 16px;
  display: grid;
  gap: 7px;
  overflow: hidden;
}

.metric-card::before {
  content: "";
  position: absolute;
  inset: 0 auto 0 0;
  width: 5px;
  background: var(--primary);
}

.metric-card[data-tone="exit"]::before {
  background: var(--warning);
}

.metric-card[data-tone="round"]::before {
  background: var(--accent);
}

.metric-card[data-tone="complete"]::before {
  background: var(--success);
}

.metric-card strong {
  color: var(--text);
  font-size: 26px;
  line-height: 1;
}

.metric-card span,
.metric-card small,
.card-foot span,
.pending-row span {
  color: var(--muted);
  font-size: 13px;
  line-height: 1.35;
}

.metric-card span {
  color: var(--soft-text);
  font-weight: 900;
  text-transform: uppercase;
}

.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
}

.project-card {
  position: relative;
  min-height: 210px;
  padding: 18px;
  display: grid;
  gap: 16px;
  overflow: hidden;
  box-shadow: var(--shadow);
}

.workspace-record {
  background:
    linear-gradient(180deg, rgba(255, 253, 249, 0.98), rgba(252, 248, 242, 0.98)),
    repeating-linear-gradient(0deg, rgba(215, 198, 177, 0.18) 0 1px, transparent 1px 34px);
}

.watermark {
  position: absolute;
  right: 12px;
  bottom: 8px;
  color: rgba(47, 125, 98, 0.12);
  font-size: 26px;
  font-weight: 900;
  pointer-events: none;
}

.watermark.muted {
  color: rgba(215, 93, 67, 0.13);
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.card-head h3 {
  margin-top: 4px;
  font-size: 18px;
  line-height: 1.35;
}

.status-pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: #e9eef6;
  color: var(--primary);
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

.status-pill.completed {
  background: #e7f5ef;
  color: var(--success);
}

.status-pill.evaluation-open {
  background: #fff3df;
  color: var(--warning);
}

.member-meter {
  display: grid;
  gap: 8px;
  align-self: end;
}

.meter-top {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  color: var(--muted);
  font-size: 13px;
  font-weight: 700;
}

.meter-bar {
  height: 8px;
  border-radius: 999px;
  background: #eadfce;
  overflow: hidden;
}

.meter-bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--primary), var(--accent));
}

.card-foot,
.pending-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.primary-btn,
.secondary-btn,
.icon-button {
  border-radius: 8px;
  padding: 9px 13px;
  font: inherit;
  font-weight: 800;
  cursor: pointer;
  border: 1px solid transparent;
  transition: transform 0.16s ease, background 0.16s ease, border-color 0.16s ease, box-shadow 0.16s ease;
}

.primary-btn:hover,
.secondary-btn:hover,
.icon-button:hover {
  transform: translateY(-1px);
}

.primary-btn {
  background: var(--primary);
  color: white;
  box-shadow: 0 10px 20px rgba(38, 63, 102, 0.16);
}

.primary-btn:hover {
  background: var(--primary-hover);
}

.secondary-btn,
.icon-button {
  background: var(--surface-soft);
  color: var(--primary);
  border-color: var(--border);
}

.warning-text {
  color: var(--warning);
}

.pending-panel {
  padding: 18px;
  display: grid;
  gap: 12px;
  box-shadow: var(--shadow);
}

.review-strip {
  border-left: 6px solid var(--warning);
  background:
    linear-gradient(135deg, rgba(255, 253, 249, 0.98), rgba(255, 247, 235, 0.96)),
    repeating-linear-gradient(90deg, rgba(166, 103, 21, 0.07) 0 1px, transparent 1px 28px);
}

.pending-list {
  display: grid;
  gap: 8px;
}

.pending-row {
  padding: 10px 0;
  border-top: 1px solid var(--border);
}

.pending-row div {
  display: grid;
  gap: 3px;
}

.empty-state {
  padding: 22px;
  color: var(--muted);
  text-align: center;
}

.state-panel {
  border-style: dashed;
  background: rgba(255, 253, 249, 0.82);
}

@media (max-width: 760px) {
  .summary-row,
  .project-grid {
    grid-template-columns: 1fr;
  }

  .workspace-hero,
  .card-foot,
  .pending-row {
    flex-direction: column;
    align-items: stretch;
  }

  .workspace-hero {
    padding: 18px;
  }
}
</style>
