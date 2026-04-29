<template>
  <section class="teacher-workspace">
    <header class="page-title">
      <div>
        <h2>Workspace</h2>
        <p>Project-level closure, artifacts, exits, and evaluations.</p>
      </div>
      <button type="button" class="icon-button" :disabled="loading" @click="fetchWorkspace">
        <el-icon><Refresh /></el-icon>
      </button>
    </header>

    <div class="summary-row">
      <div class="summary-item">
        <strong>{{ summary.projectCount || 0 }}</strong>
        <span>Projects</span>
      </div>
      <div class="summary-item">
        <strong>{{ summary.pendingTerminationCount || 0 }}</strong>
        <span>Pending Exits</span>
      </div>
      <div class="summary-item">
        <strong>{{ summary.evaluationOpenCount || 0 }}</strong>
        <span>Evaluation Open</span>
      </div>
      <div class="summary-item">
        <strong>{{ summary.completedProjectCount || 0 }}</strong>
        <span>Completed</span>
      </div>
    </div>

    <div v-if="loading" class="empty-state">Loading workspace...</div>
    <div v-else-if="!projects.length" class="empty-state">
      No project is currently attached to your teacher workspace.
    </div>

    <div v-else class="project-grid">
      <article v-for="project in projects" :key="project.projectCode" class="project-card">
        <div v-if="project.completed" class="watermark">COMPLETED</div>
        <div v-else-if="project.evaluationOpen" class="watermark muted">EVALUATION</div>

        <div class="card-head">
          <h3>{{ project.title }}</h3>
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

    <section v-if="pendingMembers.length" class="pending-panel">
      <h3>Pending Exit Requests</h3>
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
  --surface: #fffdfa;
  --surface-soft: #f7f2ea;
  --border: #e6ddd0;
  --text: #2a2a28;
  --muted: #736b61;
  --primary: #7a6856;
  --primary-hover: #675746;
  --success: #4f6c57;
  --warning: #8a6a43;
  display: grid;
  gap: 18px;
}

.page-title {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.page-title h2,
.project-card h3,
.pending-panel h3 {
  margin: 0;
  color: var(--text);
}

.page-title h2 {
  font-size: 28px;
  font-weight: 800;
}

.page-title p {
  margin: 6px 0 0;
  color: var(--muted);
}

.summary-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.summary-item,
.project-card,
.pending-panel,
.empty-state {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 8px;
}

.summary-item {
  padding: 14px 16px;
  display: grid;
  gap: 4px;
}

.summary-item strong {
  color: var(--text);
  font-size: 22px;
}

.summary-item span,
.card-foot span,
.pending-row span {
  color: var(--muted);
  font-size: 13px;
}

.project-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
}

.project-card {
  position: relative;
  min-height: 190px;
  padding: 16px;
  display: grid;
  gap: 16px;
  overflow: hidden;
}

.watermark {
  position: absolute;
  right: 14px;
  bottom: 10px;
  color: rgba(79, 108, 87, 0.12);
  font-size: 30px;
  font-weight: 900;
  pointer-events: none;
}

.watermark.muted {
  color: rgba(122, 104, 86, 0.12);
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.card-head h3 {
  font-size: 18px;
  line-height: 1.35;
}

.status-pill {
  padding: 5px 9px;
  border-radius: 999px;
  background: var(--surface-soft);
  color: var(--primary);
  font-size: 12px;
  font-weight: 800;
  white-space: nowrap;
}

.status-pill.completed {
  background: #edf4ee;
  color: var(--success);
}

.status-pill.evaluation-open {
  background: #f8f1e6;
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
  background: var(--surface-soft);
  overflow: hidden;
}

.meter-bar span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--primary);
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
}

.primary-btn {
  background: var(--primary);
  color: white;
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
  padding: 16px;
  display: grid;
  gap: 12px;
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

@media (max-width: 760px) {
  .summary-row,
  .project-grid {
    grid-template-columns: 1fr;
  }

  .page-title,
  .card-foot,
  .pending-row {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
