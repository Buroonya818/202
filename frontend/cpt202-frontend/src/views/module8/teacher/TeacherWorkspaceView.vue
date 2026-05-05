<template>
  <section class="teacher-workspace">
    <header class="workspace-hero">
      <div class="hero-copy">
        <span class="eyebrow">Teacher Workspace</span>
        <h2>Project Control Room</h2>
      </div>
    </header>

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
        :class="{ evaluated: isEvaluated(project), attention: project.pendingTerminationCount }"
      >
        <div v-if="isEvaluated(project)" class="stamp-overlay">
            <span>Evaluated</span>
        </div>

        <div class="card-head">
          <div>
            <span class="eyebrow">{{ project.projectCode }}</span>
            <h3>{{ project.title }}</h3>
          </div>
          <span class="status-pill" :class="projectStatusClass(project)">
              {{ projectStatusLabel(project) }}
          </span>
        </div>

        <div class="project-brief">
          <div class="brief-item">
            <span>Members</span>
            <strong>{{ project.currentMembers || 0 }} / {{ project.capacity || 0 }}</strong>
          </div>
        </div>

        <div v-if="project.pendingTerminationCount" class="action-note">
          <strong>Action Required</strong>
          <p>{{ project.pendingTerminationCount }} student exit request needs review.</p>
        </div>

        <div class="card-foot">
          <template v-if="isEvaluated(project)">
            <button
              type="button"
              class="primary-btn"
              @click="viewEvaluation(project)"
            >
              View Evaluation
            </button>
          </template>

          <button
            v-else-if="isEvaluationAvailable(project)"
            type="button"
            class="primary-btn evaluation-btn"
            @click="completeEvaluation(project)"
          >
            Complete Evaluation
          </button>

          <button v-else type="button" class="primary-btn" @click="openProject(project)">
            Manage the Project
          </button>
        </div>
      </article>
    </div>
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

const projects = computed(() => workspace.value.projects || [])

async function fetchWorkspace() {
    loading.value = true

    try {
        const response = await api.get('/flow/teacher/workspace')
        const data = response.data?.data || {}

        const enrichedProjects = await Promise.all(
            (data.projects || []).map((project) => enrichProjectEvaluationState(project))
        )

        workspace.value = {
            ...data,
            projects: enrichedProjects
        }
    } catch (error) {
        workspace.value = {}
        ElMessage.error(error.response?.data?.message || 'Failed to load workspace.')
    } finally {
        loading.value = false
    }
}

async function enrichProjectEvaluationState(project) {
    if (!project?.projectCode) {
        return project
    }

    try {
        const response = await api.get(`/flow/teacher/workspace/projects/${project.projectCode}`)
        const detail = response.data?.data || {}
        const members = detail.teamMembers || []

        const evaluableMembers = members.filter((member) => {
            return member.status !== 'PENDING_TERMINATION' && !member.teacherFeedback
        })

        const allTeacherEvaluated = (
            evaluableMembers.length > 0 &&
            evaluableMembers.every((member) => !!member.evaluation?.teacherEvaluated)
        )

        return {
            ...project,
            allTeacherEvaluated
        }
    } catch (error) {
        return project
    }
}

function projectStatusLabel(project) {
  if (isCompleted(project)) {
    return 'Completed'
  }

  if (isEvaluationAvailable(project)) {
    return 'Evaluation Open'
  }

  return project.closureStatus || 'Open'
}

function projectStatusClass(project) {
  if (isCompleted(project)) {
    return 'completed'
  }

  if (isEvaluationAvailable(project)) {
    return 'evaluation-open'
  }

  return statusClass(project.closureStatus)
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

function hasOutcomeDecision(project) {
    return (
        project.posterPublished === true ||
        project.posterPublishDecision === true ||
        project.posterPublishDecision === false
    )
}

function isEvaluationAvailable(project) {
    const status = String(project.closureStatus || '').toUpperCase()

    return (
        status === 'EVALUATION_OPEN' ||
        status === 'COMPLETED' ||
        hasOutcomeDecision(project)
    )
}

function isCompleted(project) {
    const status = String(project.closureStatus || '').toUpperCase()

    return (
        project.completed ||
        status === 'COMPLETED'
    )
}

function isEvaluated(project) {
    return !!project.allTeacherEvaluated
}

function completeEvaluation(project) {
  router.push({
    path: `/teacher/workspace/projects/${project.projectCode}`,
    query: {
      tab: 'evaluation'
    }
  })
}

function viewProject(project) {
  router.push({
    name: 'teacher-project-detail',
    params: {
      projectCode: project.projectCode
    }
  })
}

function viewEvaluation(project) {
  router.push({
    path: `/teacher/workspace/projects/${project.projectCode}`,
    query: {
      tab: 'evaluation',
      mode: 'readonly'
    }
  })
}

function viewPoster(project) {
  router.push({
    path: `/teacher/workspace/projects/${project.projectCode}`,
    query: {
      tab: 'closure',
      focus: 'poster'
    }
  })
}

onMounted(fetchWorkspace)
</script>

<style scoped>
    .teacher-workspace {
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
        --primary-hover: #675746;
        --primary-soft: #efe5d8;

        --success-soft: #edf4ee;
        --success-text: #4f6c57;

        --warning-soft: #f8f1e6;
        --warning-text: #8a6a43;

        --danger-soft: #faece8;
        --danger-text: #a24d45;

        --stamp-green: #d4f7e7;

        --shadow-soft: 0 10px 30px rgba(60, 46, 32, 0.06);
        --shadow-hover: 0 14px 36px rgba(60, 46, 32, 0.09);

        display: flex;
        flex-direction: column;
        gap: 22px;
        background: transparent;
        color: var(--text-main);
    }

    .workspace-hero {
        display: flex;
        align-items: flex-start;
        justify-content: space-between;
        gap: 20px;
        padding: 22px 24px;
        border-radius: 20px;
        background: var(--surface);
        border: 1px solid var(--border);
        box-shadow: var(--shadow-soft);
    }

    .hero-copy {
        display: flex;
        flex-direction: column;
        gap: 6px;
        min-width: 0;
    }

    .hero-copy .eyebrow {
        color: var(--text-soft);
        font-size: 12px;
        font-weight: 800;
        letter-spacing: 0.04em;
        text-transform: uppercase;
    }

    .hero-copy h2 {
        margin: 0;
        color: var(--text-strong);
        font-size: 24px;
        font-weight: 850;
        line-height: 1.25;
    }

    .hero-copy p {
        margin: 2px 0 0;
        color: var(--text-muted);
        font-size: 14px;
        line-height: 1.6;
        max-width: 520px;
    }

    .refresh-button {
        flex-shrink: 0;
        width: 40px;
        height: 40px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        border-radius: 12px;
        border: 1px solid var(--border);
        background: var(--surface-soft);
        cursor: pointer;
        transition:
            background 0.18s ease,
            transform 0.18s ease,
            border-color 0.18s ease;
    }

    .refresh-button:hover {
        background: var(--surface-muted);
        border-color: var(--border-strong);
        transform: translateY(-1px);
    }

    .refresh-button:active {
        transform: translateY(0);
    }

    .page-title {
        margin-bottom: 2px;
    }

    .page-title h2 {
        margin: 0 0 8px;
        color: var(--text-strong);
        font-size: 28px;
        font-weight: 850;
        line-height: 1.2;
    }

    .page-title p {
        margin: 0;
        color: var(--text-muted);
        font-size: 14px;
        line-height: 1.7;
    }

    .hub-tabs-wrapper {
        display: flex;
        justify-content: flex-start;
        margin-bottom: 8px;
    }

    .hub-tabs {
        display: inline-flex;
        gap: 0;
        padding: 6px;
        border: 1px solid var(--border);
        border-radius: 999px;
        background: var(--surface-soft);
        box-shadow: var(--shadow-soft);
    }

    .tab-btn {
        min-width: 150px;
        border: none;
        border-radius: 999px;
        background: transparent;
        color: var(--text-muted);
        padding: 10px 22px;
        font: inherit;
        font-size: 15px;
        font-weight: 800;
        cursor: pointer;
        transition:
            color 0.22s ease,
            background 0.22s ease,
            box-shadow 0.22s ease,
            transform 0.16s ease;
    }

    .tab-btn:hover {
        color: var(--text-strong);
        background: var(--surface-muted);
    }

    .tab-btn.active {
        background: var(--surface);
        color: var(--primary);
        border: 1px solid var(--border-strong);
        box-shadow: 0 4px 12px rgba(60, 46, 32, 0.06);
    }

    .active-members-panel {
        display: flex;
        flex-direction: column;
        gap: 22px;
    }

    .project-grid {
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
        gap: 24px;
    }

    .project-card {
        position: relative;
        display: flex;
        flex-direction: column;
        min-height: 260px;
        padding: 24px;
        border-radius: 20px;
        background: var(--surface);
        border: 1px solid var(--border);
        box-shadow: var(--shadow-soft);
        overflow: hidden;
        transition:
            transform 0.2s ease,
            box-shadow 0.25s ease,
            border-color 0.25s ease,
            background 0.25s ease;
    }

    .project-card:hover {
        transform: translateY(-2px);
        border-color: var(--border-strong);
        box-shadow: var(--shadow-hover);
    }

    .project-card.attention {
        border-color: #e3c4b6;
        background: linear-gradient(180deg, #fffdfa 0%, #fdf8f3 100%);
        box-shadow: 0 10px 28px rgba(162, 77, 69, 0.08);
    }

    .project-card.evaluated {
        border-color: #d6e0d5;
        background:
            linear-gradient(180deg, rgba(255, 253, 250, 0.96), rgba(248, 250, 247, 0.96));
    }

    .card-head {
        position: relative;
        z-index: 2;
        display: flex;
        align-items: flex-start;
        justify-content: space-between;
        gap: 16px;
        min-height: 135px;
        margin-bottom: 18px;
    }

    .card-head > div {
        min-width: 0;
        flex: 1;
    }

    .card-head .eyebrow {
        display: inline-block;
        margin-bottom: 7px;
        color: var(--text-soft);
        font-size: 12px;
        font-weight: 800;
        letter-spacing: 0.04em;
        text-transform: uppercase;
    }

    .card-head h3 {
        margin: 0;
        color: var(--text-strong);
        font-size: 20px;
        font-weight: 850;
        line-height: 1.32;
        overflow-wrap: anywhere;
    }

    .status-pill {
        flex: 0 0 auto;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        padding: 5px 10px;
        border-radius: 999px;
        font-size: 11px;
        font-weight: 800;
        line-height: 1.2;
        white-space: nowrap;
        text-transform: uppercase;
        border: 1px solid transparent;
    }

    .status-pill.open,
    .status-pill.active {
        background: var(--success-soft);
        color: var(--success-text);
        border-color: #d5e4d9;
    }

    .status-pill.evaluation-open {
        background: var(--warning-soft);
        color: var(--warning-text);
        border-color: #e7d8c5;
    }

    .status-pill.completed,
    .status-pill.closed {
        background: var(--surface-soft);
        color: var(--text-muted);
        border-color: var(--border);
    }

    .status-pill.archived {
        background: #f3eee6;
        color: #7a6b5c;
        border-color: #e3d8ca;
    }

    .status-pill.pending,
    .status-pill.pending-termination,
    .status-pill.pending_termination {
        background: var(--danger-soft);
        color: var(--danger-text);
        border-color: #efcfc8;
    }

    .project-brief {
        position: relative;
        z-index: 2;
        margin: 0 0 12px;
    }

    .brief-item {
        display: inline-flex;
        align-items: baseline;
        justify-content: flex-start;
        gap: 6px;
        width: fit-content;
        padding: 0;
        border: none;
        background: transparent;
        white-space: nowrap;
    }

    .brief-item span {
        display: inline;
        color: var(--text-soft);
        font-size: 13px;
        font-weight: 700;
        letter-spacing: 0;
        text-transform: none;
    }

    .brief-item span::after {
        content: ":";
    }

    .brief-item strong {
        display: inline;
        color: var(--text-strong);
        font-size: 14px;
        font-weight: 850;
        white-space: nowrap;
    }

    .member-meter {
        margin-bottom: 16px;
    }

    .meter-bar {
        width: 100%;
        height: 8px;
        border-radius: 999px;
        background: var(--primary-soft);
        overflow: hidden;
    }

    .meter-bar span {
        display: block;
        height: 100%;
        border-radius: inherit;
        background: var(--primary);
        transition: width 0.25s ease;
    }

    .action-note {
        position: relative;
        z-index: 2;
        margin-top: 2px;
        margin-bottom: 18px;
        padding: 13px 14px;
        border-radius: 14px;
        background: var(--danger-soft);
        border: 1px solid #efcfc8;
    }

    .action-note strong {
        display: block;
        margin-bottom: 4px;
        color: var(--danger-text);
        font-size: 13px;
        font-weight: 850;
    }

    .action-note p {
        margin: 0;
        color: var(--danger-text);
        font-size: 13px;
        line-height: 1.6;
    }

    .card-foot {
        position: relative;
        z-index: 2;
        display: flex;
        justify-content: flex-end;
        align-items: center;
        gap: 12px;
        margin-top: auto;
        padding-top: 4px;
        flex-wrap: wrap;
    }

    .card-foot .primary-btn,
    .card-foot .secondary-btn {
        min-width: 150px;
    }

    .evaluation-btn {
        min-width: 190px;
    }

    .project-detail-toolbar {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 18px;
        margin-bottom: 0;
        padding: 18px 20px;
        border-radius: 18px;
        background: var(--surface);
        border: 1px solid var(--border);
        box-shadow: var(--shadow-soft);
    }

    .project-detail-title {
        display: flex;
        flex-direction: column;
        gap: 4px;
        min-width: 0;
    }

    .project-detail-title .mini-label {
        font-size: 12px;
        font-weight: 800;
        color: var(--text-soft);
        text-transform: uppercase;
        letter-spacing: 0.04em;
    }

    .project-detail-title h3 {
        margin: 0;
        color: var(--text-strong);
        font-size: 20px;
        font-weight: 850;
        line-height: 1.35;
        overflow-wrap: anywhere;
    }

    .back-btn {
        flex-shrink: 0;
        margin-left: auto;
    }

    .roster-grid {
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
        gap: 24px;
    }

    .roster-grid .project-card {
        min-height: 240px;
    }

    .card-header {
        display: flex;
        justify-content: space-between;
        align-items: flex-start;
        gap: 14px;
        margin-bottom: 8px;
    }

    .card-header h4 {
        margin: 0;
        color: var(--text-strong);
        font-size: 20px;
        font-weight: 850;
        line-height: 1.32;
        overflow-wrap: anywhere;
    }

    .status-badge {
        flex: 0 0 auto;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        padding: 5px 10px;
        border-radius: 999px;
        font-size: 11px;
        font-weight: 800;
        line-height: 1.2;
        white-space: nowrap;
        text-transform: uppercase;
        border: 1px solid transparent;
    }

    .status-badge.active {
        background: var(--success-soft);
        color: var(--success-text);
        border-color: #d5e4d9;
    }

    .status-badge.pending_termination,
    .status-badge.pending-termination {
        background: var(--warning-soft);
        color: var(--warning-text);
        border-color: #e7d8c5;
    }

    .status-badge.closed {
        background: var(--surface-soft);
        color: var(--text-muted);
        border-color: var(--border);
    }

    .teacher-name {
        color: var(--text-soft);
        font-size: 13px;
        font-weight: 600;
        margin: 0 0 16px 0;
        line-height: 1.6;
    }

    .card-body {
        color: var(--text-muted);
        font-size: 14px;
        line-height: 1.7;
        flex: 1;
        margin-bottom: 24px;
    }

    .card-body p {
        margin: 0 0 8px;
        color: var(--text-muted);
        font-size: 14px;
        font-weight: 500;
        line-height: 1.7;
    }

    .card-body strong {
        color: var(--text-main);
        font-weight: 800;
    }

    .muted-info {
        color: var(--text-soft);
        font-style: italic;
    }

    .alert-text {
        color: var(--danger-text);
        background: var(--danger-soft);
        padding: 12px;
        border-radius: 10px;
        margin-top: 10px;
        font-size: 13px;
        border: 1px solid #efcfc8;
    }

    .card-actions {
        display: flex;
        gap: 12px;
        margin-top: auto;
        justify-content: flex-end;
        flex-wrap: wrap;
    }

    .center-action {
        justify-content: center;
        width: 100%;
    }

    .primary-btn,
    .secondary-btn {
        border-radius: 12px;
        padding: 10px 18px;
        font: inherit;
        font-size: 14px;
        font-weight: 800;
        cursor: pointer;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        gap: 8px;
        transition:
            transform 0.18s ease,
            background 0.18s ease,
            border-color 0.18s ease,
            box-shadow 0.18s ease,
            color 0.18s ease;
    }

    .primary-btn {
        background: var(--primary);
        color: #ffffff;
        border: 1px solid var(--primary);
        box-shadow: none;
    }

    .primary-btn:hover {
        background: var(--primary-hover);
        border-color: var(--primary-hover);
        transform: translateY(-1px);
    }

    .secondary-btn {
        background: var(--surface);
        color: var(--text-muted);
        border: 1px solid var(--border);
        box-shadow: none;
    }

    .secondary-btn:hover {
        background: var(--surface-soft);
        color: var(--text-main);
        transform: translateY(-1px);
    }

    button:disabled,
    .primary-btn:disabled,
    .secondary-btn:disabled {
        opacity: 0.52;
        cursor: not-allowed;
        transform: none;
    }

    .danger-pulse {
        animation: pulseWarning 2s infinite;
    }

    @keyframes pulseWarning {
        0% {
            box-shadow: 0 0 0 0 rgba(162, 77, 69, 0.24);
        }

        70% {
            box-shadow: 0 0 0 10px rgba(162, 77, 69, 0);
        }

        100% {
            box-shadow: 0 0 0 0 rgba(162, 77, 69, 0);
        }
    }

    .dialog-copy {
        display: grid;
        gap: 6px;
        margin-bottom: 16px;
    }

    .dialog-copy h3 {
        margin: 0;
        color: var(--text-strong);
        font-size: 18px;
    }

    .dialog-copy .muted,
    .dialog-copy p {
        margin: 0 0 16px;
        color: var(--text-muted);
        line-height: 1.7;
    }

    .reason-paper {
        background: var(--surface-soft);
        padding: 20px;
        border-radius: 12px;
        color: var(--text-main);
        font-size: 15px;
        font-family: serif;
        border-left: 4px solid var(--primary);
        margin-bottom: 20px;
        line-height: 1.8;
    }

    .eval-layout {
        display: flex;
        flex-direction: column;
        gap: 24px;
    }

    .form-section {
        background: var(--surface-soft);
        padding: 24px;
        border-radius: 16px;
        border: 1px solid var(--border);
    }

    .form-section h4 {
        margin-top: 0;
        margin-bottom: 14px;
        color: var(--text-strong);
        font-weight: 800;
    }

    .optional-survey-box {
        background: var(--surface);
        border: 1px dashed var(--border-strong);
    }

    .error-msg {
        color: var(--danger-text);
        font-size: 12px;
        margin-top: 4px;
    }

    .watermark-overlay {
        position: absolute;
        inset: 0;
        z-index: 0;
        pointer-events: none;
        display: flex;
        justify-content: center;
        align-items: center;
        opacity: 0.1;
        transform: rotate(-15deg);
    }

    .watermark-text {
        display: block;
        border: 6px solid var(--success-text);
        border-radius: 22px;
        padding: 16px 34px;
        color: var(--success-text);
        font-size: 52px;
        font-weight: 900;
        text-transform: uppercase;
        letter-spacing: 0.08em;
    }

    .project-card .stamp-overlay {
        position: absolute;
        left: 0;
        right: auto;
        bottom: 76px;
        top: auto;
        z-index: 0;
        pointer-events: none;
        opacity: 0.9;
        transform: rotate(-13deg);
    }

    .project-card .stamp-overlay span {
        display: block;
        border: 6px solid var(--stamp-green);
        border-radius: 22px;
        padding: 16px 34px;
        color: var(--stamp-green);
        font-size: 52px;
        font-weight: 900;
        text-transform: uppercase;
        letter-spacing: 0.08em;
    }

    .fade-slide-enter-active,
    .fade-slide-leave-active {
        transition: all 0.24s ease-out;
    }

    .fade-slide-enter-from {
        opacity: 0;
        transform: translateY(12px);
    }

    .fade-slide-leave-to {
        opacity: 0;
        transform: translateY(-12px);
    }

    @media (max-width: 760px) {
        .teacher-workspace {
            gap: 18px;
        }

        .project-grid,
        .roster-grid {
            grid-template-columns: 1fr;
        }

        .hub-tabs,
        .tab-btn {
            width: 100%;
        }

        .hub-tabs {
            display: grid;
        }

        .card-head,
        .card-header,
        .project-detail-toolbar {
            flex-direction: column;
            align-items: stretch;
        }

        .status-pill,
        .status-badge {
            width: fit-content;
        }

        .brief-item {
            align-items: flex-start;
        }

        .card-foot,
        .card-actions {
            justify-content: stretch;
        }

        .card-foot .primary-btn,
        .card-actions .primary-btn,
        .card-actions .secondary-btn,
        .back-btn {
            width: 100%;
        }

        .back-btn {
            margin-left: 0;
        }
    }
</style>
