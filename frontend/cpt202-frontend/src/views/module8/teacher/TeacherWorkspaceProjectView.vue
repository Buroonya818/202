<template>
    <section class="project-workspace">
        <header class="workspace-hero project-hero">
            <button type="button" class="icon-button" aria-label="Back to teacher workspace" @click="router.push('/teacher/workspace')">
                <el-icon><ArrowLeft /></el-icon>
            </button>

            <div class="hero-copy">
                <span class="eyebrow">Project Workspace</span>
                <h2>{{ project.title || 'Project Workspace' }}</h2>
                <p>{{ project.projectCode || projectCode }} / {{ project.currentMembers || 0 }} of {{ project.capacity || 0 }} members</p>
            </div>

            <button type="button" class="icon-button refresh-button" :disabled="loading" aria-label="Refresh project workspace" @click="fetchProject">
                <el-icon><Refresh /></el-icon>
            </button>
        </header>

        <div v-if="loading" class="state-card">Loading project workspace...</div>

        <template v-else>
            <div class="closure-strip">
                <article class="metric-card tone-purple">
                    <span>Closure</span>
                    <strong>{{ projectStageLabel }}</strong>
                </article>

                <article class="metric-card tone-peach">
                    <span>Members</span>
                    <strong>{{ project.currentMembers || 0 }} / {{ project.capacity || 0 }}</strong>
                </article>

                <article class="metric-card tone-blue">
                    <span>Poster</span>
                    <strong>{{ posterState }}</strong>
                </article>

                <article class="metric-card tone-sage">
                    <span>Pending Exits</span>
                    <strong>{{ closure.pendingTerminationCount || 0 }}</strong>
                </article>
            </div>

            <div class="hub-tabs-wrapper">
                <div class="hub-tabs" role="tablist" aria-label="Project workspace sections">
                    <button
                        type="button"
                        class="tab-btn"
                        :class="{ active: activeTab === 'members' }"
                        role="tab"
                        :aria-selected="activeTab === 'members'"
                        @click="activeTab = 'members'"
                    >
                        Team Members
                    </button>

                    <button
                        type="button"
                        class="tab-btn"
                        :class="{ active: activeTab === 'closure' }"
                        role="tab"
                        :aria-selected="activeTab === 'closure'"
                        @click="activeTab = 'closure'"
                    >
                        Project Closure
                    </button>
                </div>
            </div>

            <transition name="fade-slide" mode="out-in">
                <section v-if="activeTab === 'members'" key="members" class="tab-content-area">
                    <div v-if="!teamMembers.length" class="state-card">No members are currently attached to this project.</div>

                    <div v-else class="member-grid">
                        <article
                            v-for="member in teamMembers"
                            :key="member.memberId"
                            class="member-card"
                            :class="{
                                warning: member.status === 'PENDING_TERMINATION',
                                completed: isMemberArchived(member)
                            }"
                        >
                            <div class="member-shell">
                                <div class="member-topline">
                                    <div class="member-identity">
                                        <h3>{{ member.studentName }}</h3>
                                    </div>

                                    <span class="status-pill" :class="memberStatusClass(member)">
                                        {{ memberStatusLabel(member) }}
                                    </span>
                                </div>

                                <div class="member-meta">
                                    <p class="student-line">Student ID: {{ member.studentNo || member.studentId || 'Unavailable' }}</p>

                                    <p v-if="member.status === 'PENDING_TERMINATION'" class="status-note warning-note">
                                        This member has requested to leave the project and is waiting for your review.
                                    </p>

                                    <p v-else-if="isMemberArchived(member)" class="status-note success-note">
                                        This member has completed the project and the teacher evaluation is already on file.
                                    </p>

                                    <p v-else class="status-note">
                                        This member is actively participating in the project. No immediate actions required.
                                    </p>
                                </div>

                                <div v-if="member.status === 'PENDING_TERMINATION'" class="notice-box">
                                    <span>Action Required</span>
                                    <p>
                                        The student has submitted a termination request. Please review the request and decide whether
                                        to approve or reject it.
                                    </p>
                                </div>

                                <div class="member-facts">
                                    <div>
                                        <span>Academic Profile</span>
                                        <strong>{{ [member.department, member.major, member.grade].filter(Boolean).join(' / ') || 'Profile unavailable' }}</strong>
                                    </div>

                                    <div>
                                        <span>Project Role</span>
                                        <strong>{{ member.role || 'Member' }}</strong>
                                    </div>
                                </div>

                                <div class="member-actions">
                                    <button
                                        v-if="member.status === 'PENDING_TERMINATION'"
                                        type="button"
                                        class="primary-btn review-btn"
                                        :disabled="!member.canDecideTermination"
                                        @click="openTerminationDialog(member)"
                                    >
                                        Review Request
                                    </button>

                                    <template v-else>
                                        <button
                                            type="button"
                                            class="ghost-btn view-profile-btn"
                                            :disabled="!member.applicationId"
                                            @click="viewMemberProfile(member)"
                                        >
                                            View Profile
                                        </button>

                                        <button
                                            v-if="canEvaluateProject"
                                            type="button"
                                            class="primary-btn evaluation-submit-btn"
                                            :disabled="!member.evaluation?.teacherEvaluated && route.query.mode === 'readonly'"
                                            @click="handleEvaluationClick(member)"
                                        >
                                            {{ member.evaluation?.teacherEvaluated ? 'Submitted' : 'Evaluate' }}
                                        </button>
                                    </template>
                                </div>

                                <div v-if="isMemberArchived(member)" class="stamp-overlay small">
                                    <span>Completed</span>
                                </div>
                            </div>
                        </article>
                    </div>
                </section>

                <section v-else key="closure" class="tab-content-area">
                    <div class="closure-layout">
                        <ProjectOutcomePanel
                            eyebrow="Project Closure"
                            title="Project Outcome"
                            description="This shared final poster and optional 300-character summary are locked after you publish or keep the outcome private."
                            :poster-url="closure.posterUrl || ''"
                            :poster-filename="closure.posterOriginalFilename || ''"
                            :poster-updated-by="closure.posterUpdatedByName || ''"
                            :poster-updated-at="closure.posterUpdatedAt || ''"
                            :project-summary="closure.projectSummary || ''"
                            :summary-updated-by="closure.summaryUpdatedByName || ''"
                            :summary-updated-at="closure.summaryUpdatedAt || ''"
                            :published="!!closure.posterPublished"
                            :publication-decision="closure.posterPublishDecision"
                            :editable="true"
                            :upload-disabled="!closure.canUpload"
                            :uploading-poster="uploadingPoster"
                            :saving-summary="savingSummary"
                            poster-empty-title="No outcome poster uploaded"
                            poster-empty-text="Upload the shared final poster before publishing the project outcome."
                            summary-empty-text="No project summary has been added yet."
                            summary-placeholder="Summarize the final project result in 300 characters or fewer."
                            @upload-poster="uploadPoster"
                            @save-summary="saveProjectSummary"
                        />

                        <section class="panel closure-decision-panel">
                            <article class="closure-task poster-task">
                                <span class="eyebrow">Outcome Decision</span>
                                <h3>{{ posterState }}</h3>
                                <p>Publish sends the outcome to public project surfaces. Keep Private still ends closure preparation and unlocks evaluation.</p>

                                <div class="action-row">
                                    <button type="button" class="secondary-btn" :disabled="!canDecideOutcome" @click="decidePoster(true)">
                                        Publish
                                    </button>

                                    <button type="button" class="ghost-btn" :disabled="!canDecideOutcome" @click="decidePoster(false)">
                                        Keep Private
                                    </button>
                                </div>
                            </article>
                        </section>
                    </div>
                </section>
            </transition>
        </template>

        <el-dialog v-model="terminationDialog" width="560px" title="Review Exit Request">
            <div class="dialog-copy">
                <h3>{{ selectedMember?.studentName }}</h3>
                <p>{{ selectedMember?.terminationReason || 'No reason provided.' }}</p>
            </div>

            <el-form label-position="top">
                <el-form-item label="Feedback for rejection">
                    <el-input v-model="terminationFeedback" type="textarea" :rows="4" maxlength="1000" show-word-limit />
                </el-form-item>
            </el-form>

            <template #footer>
                <el-button @click="terminationDialog = false">Cancel</el-button>
                <el-button type="danger" plain :loading="submittingTermination" @click="decideTermination(false)">Reject Exit</el-button>
                <el-button type="primary" :loading="submittingTermination" @click="decideTermination(true)">Approve Exit</el-button>
            </template>
        </el-dialog>

        <el-dialog v-model="teacherEvaluationDialog" width="620px" title="Teacher Evaluation">
            <div class="dialog-copy">
                <h3>{{ selectedMember?.studentName }}</h3>
                <p>Advice is required before project completion.</p>
            </div>

            <el-form label-position="top">
                <el-form-item label="Feedback" :class="{ 'is-error': evaluationError && !teacherEvaluationForm.teacherAdvice.trim() }">
                    <el-input v-model="teacherEvaluationForm.teacherAdvice" type="textarea" :rows="5" maxlength="2000" show-word-limit />
                </el-form-item>
            </el-form>

            <template #footer>
                <el-button @click="teacherEvaluationDialog = false">Cancel</el-button>
                <el-button type="primary" :loading="submittingEvaluation" @click="submitTeacherEvaluation">Submit</el-button>
            </template>
        </el-dialog>

        <el-dialog v-model="teacherEvaluationDetailDialog" width="620px" title="Submitted Teacher Evaluation">
            <div class="evaluation-detail-panel">
                <div class="evaluation-detail-head">
                    <h3>{{ selectedMember?.studentName }}</h3>
                    <p>Teacher evaluation has already been submitted.</p>
                </div>

                <div class="evaluation-detail-card">
                    <span>Feedback</span>
                    <p>
                        {{ selectedMember?.evaluation?.teacherAdvice || 'No feedback content available.' }}
                    </p>
                </div>
            </div>

            <template #footer>
                <el-button type="primary" @click="teacherEvaluationDetailDialog = false">
                    Close
                </el-button>
            </template>
        </el-dialog>
    </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ProjectOutcomePanel from '@/components/ProjectOutcomePanel.vue'
import api from '@/lib/api'

const route = useRoute()
const router = useRouter()
const activeTab = ref(route.query.tab === 'closure' ? 'closure' : 'members')
const loading = ref(false)
const workspaceProject = ref({})
const selectedMember = ref(null)
const terminationDialog = ref(false)
const terminationFeedback = ref('')
const submittingTermination = ref(false)
const teacherEvaluationDialog = ref(false)
const evaluationError = ref(false)
const submittingEvaluation = ref(false)
const teacherEvaluationDetailDialog = ref(false)
const uploadingPoster = ref(false)
const savingSummary = ref(false)

const teacherEvaluationForm = reactive({
    teacherAdvice: ''
})

const projectCode = computed(() => String(route.params.projectCode || ''))
const project = computed(() => workspaceProject.value.project || {})
const closure = computed(() => workspaceProject.value.closure || {})
const teamMembers = computed(() => workspaceProject.value.teamMembers || [])

const evaluableMembers = computed(() => {
    return teamMembers.value.filter((member) => {
        return member.status !== 'PENDING_TERMINATION'
    })
})

const allMembersArchived = computed(() => {
    return (
        evaluableMembers.value.length > 0 &&
        evaluableMembers.value.every((member) => !!member.evaluation?.teacherEvaluated)
    )
})

const outcomeDecisionMade = computed(() => {
    return (
        closure.value.posterPublished === true ||
        closure.value.posterPublishDecision === true ||
        closure.value.posterPublishDecision === false
    )
})

const projectStageStatus = computed(() => {
    const status = String(closure.value.closureStatus || '').toUpperCase()

    if (
        status === 'ARCHIVED' ||
        status === 'COMPLETED' ||
        allMembersArchived.value
    ) {
        return 'ARCHIVED'
    }

    if (
        status === 'EVALUATION_OPEN' ||
        outcomeDecisionMade.value
    ) {
        return 'EVALUATION_OPEN'
    }

    return status || 'OPEN'
})

const projectStageLabel = computed(() => {
    if (projectStageStatus.value === 'ARCHIVED') {
        return 'Archived'
    }

    if (projectStageStatus.value === 'EVALUATION_OPEN') {
        return 'Evaluation Open'
    }

    return 'Open'
})

const posterState = computed(() => {
    if (closure.value.posterPublished) return 'Published'
    if (closure.value.posterPublishDecision === false) return 'Private'
    if (closure.value.posterUrl) return 'Uploaded'
    return 'Pending'
})

const canDecideOutcome = computed(() => closure.value.closureStatus === 'OPEN' && !!closure.value.posterUrl)

const canEvaluateProject = computed(() => {
    return (
        projectStageStatus.value === 'EVALUATION_OPEN' ||
        projectStageStatus.value === 'ARCHIVED'
    )
})

async function fetchProject() {
    loading.value = true

    try {
        const response = await api.get(`/flow/teacher/workspace/projects/${projectCode.value}`)
        workspaceProject.value = response.data?.data || {}

        if (route.query.tab === 'evaluation') {
            activeTab.value = 'members'
        }
    } catch (error) {
        workspaceProject.value = {}
        ElMessage.error(error.response?.data?.message || 'Failed to load project workspace.')
    } finally {
        loading.value = false
    }
}

function statusClass(status = '') {
    return String(status || 'ACTIVE').toLowerCase().replaceAll('_', '-')
}

function isMemberArchived(member) {
    return !!member.evaluation?.teacherEvaluated
}

function memberStatusLabel(member) {
    if (isMemberArchived(member)) {
        return 'Archived'
    }

    if (member.status === 'PENDING_TERMINATION') {
        return 'Pending Termination'
    }

    if (projectStageStatus.value === 'EVALUATION_OPEN') {
        return 'Evaluation Open'
    }

    return member.status || 'Active'
}

function memberStatusClass(member) {
    if (isMemberArchived(member)) {
        return 'archived'
    }

    if (member.status === 'PENDING_TERMINATION') {
        return 'pending-termination'
    }

    if (projectStageStatus.value === 'EVALUATION_OPEN') {
        return 'evaluation-open'
    }

    return statusClass(member.status)
}

function isEvaluationExempt(member) {
    return false
}

async function uploadPoster(file) {
    if (!file) return

    const formData = new FormData()
    formData.append('file', file)
    uploadingPoster.value = true

    try {
        await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/poster`, formData)
        ElMessage.success('Outcome poster uploaded.')
        await fetchProject()
    } catch (error) {
        ElMessage.error(error.response?.data?.message || 'Poster upload failed.')
    } finally {
        uploadingPoster.value = false
    }
}

async function saveProjectSummary(summary) {
    if (summary.length > 300) {
        ElMessage.warning('Project summary must be at most 300 characters.')
        return
    }

    savingSummary.value = true

    try {
        await api.put(`/flow/teacher/workspace/projects/${projectCode.value}/summary`, { summary })
        ElMessage.success('Project summary saved.')
        await fetchProject()
    } catch (error) {
        ElMessage.error(error.response?.data?.message || 'Project summary save failed.')
    } finally {
        savingSummary.value = false
    }
}

async function decidePoster(publish) {
    if (!closure.value.posterUrl) {
        ElMessage.warning('Upload the final poster before making the outcome decision.')
        return
    }

    const summaryNote = closure.value.projectSummary ? '' : ' The summary is empty; you can continue, but only the poster will appear where public display is enabled.'

    try {
        await ElMessageBox.confirm(
            `This decision ends closure preparation, locks the Project Outcome, and unlocks evaluation. The page will stay here after saving.${summaryNote}`,
            publish ? 'Publish Project Outcome' : 'Keep Project Outcome Private',
            {
                confirmButtonText: publish ? 'Publish' : 'Keep Private',
                cancelButtonText: 'Cancel',
                type: publish ? 'success' : 'warning'
            }
        )
    } catch {
        return
    }

    try {
        await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/poster-publication`, { publish })
        ElMessage.success(publish ? 'Project outcome published.' : 'Project outcome kept private.')
        await fetchProject()
    } catch (error) {
        ElMessage.error(error.response?.data?.message || 'Poster decision failed.')
    }
}

function viewMemberProfile(member) {
    if (!member.applicationId) {
        ElMessage.warning('This member profile is not available.')
        return
    }

    router.push({
        name: 'teacher-application-candidate',
        params: {
            applicationId: member.applicationId
        }
    })
}

function openTerminationDialog(member) {
    selectedMember.value = member
    terminationFeedback.value = ''
    terminationDialog.value = true
}

async function decideTermination(approved) {
    if (!approved && !terminationFeedback.value.trim()) {
        ElMessage.warning('Feedback is required when rejecting an exit request.')
        return
    }

    submittingTermination.value = true

    try {
        await api.post(`/flow/teacher/members/${selectedMember.value.memberId}/termination-decision`, {
            approved,
            feedback: approved ? 'Approved by supervisor.' : terminationFeedback.value.trim()
        })

        ElMessage.success(approved ? 'Exit approved.' : 'Exit rejected.')
        terminationDialog.value = false
        await fetchProject()
    } catch (error) {
        ElMessage.error(error.response?.data?.message || 'Exit decision failed.')
    } finally {
        submittingTermination.value = false
    }
}

function openTeacherEvaluation(member) {
    selectedMember.value = member
    teacherEvaluationForm.teacherAdvice = member.evaluation?.teacherAdvice || ''
    evaluationError.value = false
    teacherEvaluationDialog.value = true
}

function handleEvaluationClick(member) {
    if (member.evaluation?.teacherEvaluated) {
        openTeacherEvaluationDetail(member)
        return
    }

    openTeacherEvaluation(member)
}

function openTeacherEvaluationDetail(member) {
    selectedMember.value = member
    teacherEvaluationDetailDialog.value = true
}

function markMemberEvaluationLocally(memberId, teacherAdvice) {
    const members = workspaceProject.value.teamMembers || []

    const targetMember = members.find((member) => {
        return String(member.memberId) === String(memberId)
    })

    if (!targetMember) {
        return
    }

    targetMember.evaluation = {
        ...(targetMember.evaluation || {}),
        teacherEvaluated: true,
        teacherAdvice
    }

    selectedMember.value = targetMember
}

function openFirstPendingEvaluation() {
    if (!canEvaluateProject.value) {
        return
    }

    if (!teamMembers.value.length) {
        ElMessage.warning('No team members are available for evaluation.')
        return
    }

    const pendingMember = teamMembers.value.find((member) => {
        return member.status !== 'PENDING_TERMINATION' && !member.evaluation?.teacherEvaluated
    })

    if (!pendingMember) {
        ElMessage.info('All teacher evaluations have already been submitted.')
        return
    }

    openTeacherEvaluation(pendingMember)
}

async function submitTeacherEvaluation() {
    const advice = teacherEvaluationForm.teacherAdvice.trim()

    if (!advice) {
        evaluationError.value = true
        return
    }

    submittingEvaluation.value = true

    try {
        await api.post(`/flow/teacher/workspace/projects/${projectCode.value}/members/${selectedMember.value.memberId}/evaluation`, {
            teacherAdvice: advice
        })

        markMemberEvaluationLocally(selectedMember.value.memberId, advice)

        ElMessage.success('Teacher evaluation submitted.')
        teacherEvaluationDialog.value = false

        await fetchProject()

        markMemberEvaluationLocally(selectedMember.value.memberId, advice)
    } catch (error) {
        ElMessage.error(error.response?.data?.message || 'Teacher evaluation failed.')
    } finally {
        submittingEvaluation.value = false
    }
}

watch(
  () => route.query.tab,
  (tab) => {
    if (tab === 'closure') {
      activeTab.value = 'closure'
    } else {
      activeTab.value = 'members'
    }
  }
)

watch(projectCode, fetchProject)
onMounted(fetchProject)
</script>

<style scoped>
.project-workspace {
    --surface: #fffdf9;
    --surface-soft: #f8f4ee;
    --surface-muted: #f2ebe2;
    --border: #e7ddd0;
    --border-strong: #dbcdbd;
    --text: #3a322c;
    --heading: #261f1a;
    --muted: #81756b;
    --soft: #aa9d90;
    --coral: #b05d4f;
    --coral-soft: #f8ece8;
    --blue: #5a84a7;
    --blue-soft: #edf3f8;
    --purple: #8f7a68;
    --purple-soft: #f3ece3;
    --sage: #6e8a70;
    --sage-soft: #edf3ec;
    --warning: #b5774f;
    --warning-soft: #f9f0e6;
    --danger: #a24d45;
    --danger-soft: #fbeceb;
    --stamp-green: #d4f7e7;
    --shadow: 0 22px 44px rgba(94, 74, 52, 0.08);

    display: grid;
    gap: 20px;
    color: var(--text);
}

.workspace-hero {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr) auto;
    gap: 14px;
    align-items: flex-start;
    padding: 24px;
    border: 1px solid var(--border);
    border-radius: 28px;
    background:
        radial-gradient(circle at top left, rgba(255, 255, 255, 0.96), rgba(250, 241, 233, 0.86) 42%, rgba(247, 238, 230, 0.96) 100%);
    box-shadow: var(--shadow);
}

.hero-copy {
    display: grid;
    gap: 8px;
    min-width: 0;
}

.eyebrow,
.metric-card span {
    color: var(--coral);
    font-size: 12px;
    font-weight: 800;
    letter-spacing: 0.06em;
    text-transform: uppercase;
}

.workspace-hero h2,
.metric-card strong,
.panel h3,
.closure-task h3,
.dialog-copy h3 {
    margin: 0;
    color: var(--heading);
}

.workspace-hero h2 {
    font-size: clamp(28px, 4vw, 38px);
    line-height: 1.05;
    font-weight: 800;
}

.workspace-hero p,
.panel p,
.closure-task p,
.dialog-copy p {
    margin: 0;
    color: var(--muted);
    line-height: 1.6;
}

.closure-strip {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 14px;
}

.metric-card,
.panel,
.state-card,
.closure-task,
.mini-empty,
.artifact-row {
    border: 1px solid var(--border);
    background: var(--surface);
    border-radius: 24px;
}

.metric-card {
    display: grid;
    gap: 10px;
    min-height: 112px;
    padding: 20px;
    box-shadow: var(--shadow);
}

.metric-card strong {
    font-size: 24px;
    line-height: 1.15;
    overflow-wrap: anywhere;
}

.metric-card.tone-purple {
    background: var(--purple-soft);
}

.metric-card.tone-peach {
    background: #fbf2e7;
}

.metric-card.tone-blue {
    background: var(--blue-soft);
}

.metric-card.tone-sage {
    background: var(--sage-soft);
}

.hub-tabs-wrapper {
    display: flex;
    justify-content: flex-start;
}

.hub-tabs {
    display: inline-flex;
    gap: 0;
    padding: 6px;
    border: 1px solid var(--border);
    border-radius: 999px;
    background: #efe8de;
}

.tab-btn {
    min-width: 150px;
    border: none;
    border-radius: 999px;
    background: transparent;
    color: #7f7267;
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
    color: var(--heading);
}

.tab-btn.active {
    background: #fffdfa;
    color: var(--coral);
    box-shadow: 0 8px 18px rgba(94, 74, 52, 0.09);
}

.tab-content-area {
    display: grid;
    gap: 16px;
}

.member-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(430px, 1fr));
    gap: 24px;
}

.member-card {
    position: relative;
    min-height: 180px;
    border-radius: 30px;
    background:
        linear-gradient(180deg, rgba(255, 255, 255, 0.96), rgba(252, 247, 241, 0.96));
    border: 1px solid rgba(219, 205, 189, 0.9);
    box-shadow: 0 20px 42px rgba(96, 78, 59, 0.08);
    overflow: hidden;
}

.member-card::before {
    content: '';
    position: absolute;
    inset: 0;
    z-index: 0;
    background:
        radial-gradient(circle at top right, rgba(255, 255, 255, 0.92), transparent 34%),
        linear-gradient(180deg, rgba(255, 248, 241, 0.7), rgba(255, 255, 255, 0));
    pointer-events: none;
}

.member-card.warning {
    background: linear-gradient(180deg, #fffdf9 0%, #fff6f4 100%);
    border-color: #e9c9c3;
    box-shadow: 0 22px 44px rgba(162, 77, 69, 0.1);
}

.member-card.completed {
    border-color: #d6e0d5;
}

.member-shell {
    position: relative;
    z-index: 1;
    display: flex;
    flex-direction: column;
    gap: 14px;
    min-height: 100%;
    padding: 20px;
}

.member-topline {
    position: relative;
    z-index: 2;
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 16px;
}

.member-identity {
    min-width: 0;
}

.member-card h3 {
    margin: 0;
    font-size: 18px;
    line-height: 1.06;
    font-weight: 800;
    color: var(--heading);
    overflow-wrap: anywhere;
}

.project-line,
.student-line {
    margin: 0;
    color: #7e7368;
    font-size: 14px;
    line-height: 1.6;
    font-weight: 700;
}

.project-line {
    margin-top: 10px;
}

.member-meta {
    position: relative;
    z-index: 2;
    display: grid;
    gap: 10px;
}

.status-note {
    margin: 0;
    color: #968878;
    font-size: 13px;
    line-height: 1.5;
    font-style: italic;
}

.warning-note {
    color: #9e635b;
}

.success-note {
    color: #7e7368;
}

.status-pill {
    flex: 0 0 auto;
    border-radius: 999px;
    padding: 9px 16px;
    font-size: 11px;
    font-weight: 800;
    line-height: 1;
    text-transform: uppercase;
    letter-spacing: 0.04em;
    border: 1px solid transparent;
    background: #eef3ed;
    color: #6a7f69;
    white-space: nowrap;
}

.status-pill.archived {
    background: #f3eee6;
    color: #7a6b5c;
    border-color: #e3d8ca;
}

.status-pill.active {
    background: #edf4ee;
    color: #5d755e;
    border-color: #d8e3d7;
}

.status-pill.evaluation-open {
    background: #f9f0e6;
    color: #8a6a43;
    border-color: #e7d8c5;
}

.status-pill.pending-termination {
    background: #fbf1e6;
    color: #97704b;
    border-color: #efdcca;
}

.member-facts {
    display: none;
}

.member-facts div {
    padding: 15px 16px;
    border-radius: 18px;
    border: 1px solid rgba(231, 221, 208, 0.95);
    background: rgba(248, 244, 238, 0.9);
}

.member-facts span,
.notice-box span,
.evaluation-box span {
    color: var(--soft);
    font-size: 11px;
    font-weight: 800;
    letter-spacing: 0.08em;
    text-transform: uppercase;
}

.member-facts strong,
.evaluation-box strong {
    display: block;
    margin-top: 8px;
    color: var(--text);
    font-size: 14px;
    line-height: 1.55;
    overflow-wrap: anywhere;
}

.notice-box {
    position: relative;
    z-index: 2;
    display: grid;
    gap: 10px;
    border: 1px solid #efcbc4;
    background: linear-gradient(180deg, rgba(252, 238, 236, 0.98), rgba(250, 231, 228, 0.86));
    box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.7);
    padding: 10px;
    border-radius: 12px;
}

.notice-box p {
    margin: 0;
    color: var(--danger);
    font-size: 15px;
    line-height: 1.65;
}

.evaluation-box {
    position: relative;
    z-index: 2;
    display: flex;
    flex-direction: column;
    align-items: stretch;
    gap: 14px;
    padding: 15px 16px;
    border-radius: 18px;
    border: 1px solid rgba(231, 221, 208, 0.95);
    background: rgba(248, 244, 238, 0.9);
}

.evaluation-content {
    display: grid;
    gap: 8px;
}

.evaluation-submit-btn {
    align-self: flex-end;
    min-width: 174px;
}

.evaluation-box.muted-box {
    display: grid;
    color: var(--muted);
    border-style: dashed;
}

.evaluation-box.muted-box p {
    margin: 0;
    color: var(--muted);
    font-size: 13px;
    line-height: 1.6;
}

.member-actions {
    position: relative;
    z-index: 2;
    margin-top: auto;
    display: flex;
    justify-content: flex-end;
    align-items: center;
    gap: 14px;
    flex-wrap: wrap;
    padding-top: 18px;
}

.evaluation-submit-btn,
.view-profile-btn {
    width: 174px;
}

.primary-btn,
.secondary-btn,
.ghost-btn,
.icon-button {
    border: 1px solid transparent;
    border-radius: 16px;
    padding: 11px 18px;
    font: inherit;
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
        box-shadow 0.18s ease;
}

.primary-btn:hover,
.secondary-btn:hover,
.ghost-btn:hover,
.icon-button:hover {
    transform: translateY(-1px);
}

.review-btn {
    min-width: 180px;
}

.primary-btn {
    background: #7f6b58;
    color: #ffffff;
    box-shadow: 0 14px 26px rgba(96, 78, 59, 0.18);
}

.secondary-btn,
.icon-button {
    background: var(--coral-soft);
    color: var(--coral);
    border-color: #edd8d0;
}

.ghost-btn {
    background: #fffdfa;
    color: #74695f;
    border-color: var(--border);
}

.secondary-btn.disabled,
button:disabled,
.link-button:disabled {
    opacity: 0.52;
    cursor: not-allowed;
}

.mini-empty,
.state-card {
    padding: 22px;
    color: var(--muted);
    border-style: dashed;
    background: var(--surface);
}

.state-card {
    text-align: center;
}

.closure-layout {
    display: grid;
    gap: 16px;
}

.panel {
    display: grid;
    gap: 18px;
    padding: 22px;
    box-shadow: var(--shadow);
}

.closure-decision-panel {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
    padding: 0;
    border: none;
    background: transparent;
    box-shadow: none;
}

.closure-task {
    display: grid;
    align-content: space-between;
    gap: 14px;
    min-height: 270px;
    padding: 20px;
    box-shadow: var(--shadow);
}

.poster-task {
    background: #fff8f2;
}

.action-row {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
}

.dialog-copy {
    display: grid;
    gap: 6px;
    margin-bottom: 16px;
}

.stamp-overlay {
    position: absolute;
    z-index: 0;
    pointer-events: none;
}

.stamp-overlay span {
    display: block;
    text-transform: uppercase;
}

/* Student member card completed watermark: same style as project card */
.member-card .stamp-overlay {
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

.member-card .stamp-overlay span {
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

.evaluation-action {
    position: relative;
    z-index: 2;
    display: flex;
    justify-content: flex-end;
    align-items: center;
    margin-top: auto;
    padding-top: 18px;
}

.evaluation-submit-btn {
    min-width: 174px;
}

.evaluation-detail-panel {
    display: grid;
    gap: 16px;
}

.evaluation-detail-head {
    display: grid;
    gap: 6px;
}

.evaluation-detail-head h3 {
    margin: 0;
    color: var(--heading);
    font-size: 18px;
    font-weight: 800;
}

.evaluation-detail-head p {
    margin: 0;
    color: var(--muted);
    font-size: 14px;
    line-height: 1.6;
}

.evaluation-detail-card {
    display: grid;
    gap: 8px;
    padding: 16px;
    border-radius: 16px;
    border: 1px solid var(--border);
    background: var(--surface-soft);
}

.evaluation-detail-card span {
    color: var(--soft);
    font-size: 11px;
    font-weight: 800;
    letter-spacing: 0.08em;
    text-transform: uppercase;
}

.evaluation-detail-card p {
    margin: 0;
    color: var(--text);
    font-size: 14px;
    line-height: 1.7;
    white-space: pre-wrap;
}

@media (max-width: 1080px) {
    .closure-strip {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 760px) {
    .workspace-hero {
        grid-template-columns: 1fr;
    }

    .closure-strip,
    .member-facts {
        grid-template-columns: 1fr;
    }

    .member-grid {
        grid-template-columns: 1fr;
    }

    .member-topline,
    .evaluation-box,
    .member-actions {
        flex-direction: column;
        align-items: stretch;
    }

    .evaluation-submit-btn {
        align-self: stretch;
    }

    .hub-tabs,
    .tab-btn {
        width: 100%;
    }

    .hub-tabs {
        display: grid;
    }

    .member-card {
        min-height: auto;
    }
}
</style>