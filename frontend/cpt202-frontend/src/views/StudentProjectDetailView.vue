<template>
    <section class="project-detail-page">
        <div v-if="loading" class="state-card">
            <p>Loading project details...</p>
        </div>

        <div v-else-if="!project" class="state-card">
            <p>Project not found.</p>
            <button class="back-btn" @click="goBack">← Back</button>
        </div>

        <div v-else class="detail-wrapper">
            <div class="detail-card">
                <div class="detail-header">
                    <button class="back-btn" @click="goBack">← Back</button>
                </div>

                <section class="hero-section">
                    <div class="hero-left">
                        <p class="detail-code">Project Code: {{ project.projectCode }}</p>
                        <h1>{{ text(project.title) || 'Untitled Project' }}</h1>
                        <p class="teacher-line">{{ teacherLine(project.teacher) }}</p>

                        <div class="tag-row">
                            <span v-for="tag in projectTags(project)" :key="tag">{{ tag }}</span>
                            <span v-if="projectTags(project).length === 0">No tags</span>
                        </div>
                    </div>
                </section>

                <section class="detail-section">
                    <h2>Basic Information</h2>
                    <div class="meta-grid">
                        <div class="meta-card">
                            <span class="meta-label">Project Code</span>
                            <strong>{{ project.projectCode || '-' }}</strong>
                        </div>
                        <div class="meta-card">
                            <span class="meta-label">Capacity</span>
                            <strong>{{ project.capacity ?? '-' }} Students</strong>
                        </div>
                        <div class="meta-card">
                            <span class="meta-label">Supervisor</span>
                            <strong>{{ text(project.teacher?.name) || 'TBD' }}</strong>
                        </div>
                    </div>
                </section>

                <section class="detail-section">
                    <h2>Description</h2>
                    <p>{{ text(project.description) || 'No description available.' }}</p>
                </section>

                <section class="detail-section">
                    <h2>Skills / Tags</h2>
                    <div class="tag-row">
                        <span v-for="tag in projectTags(project)" :key="tag">{{ tag }}</span>
                        <span v-if="projectTags(project).length === 0">No skills provided</span>
                    </div>
                </section>

                <section class="detail-section">
                    <h2>Teacher Information</h2>
                    <div class="teacher-grid">
                        <div class="teacher-item">
                            <span class="meta-label">Name</span>
                            <strong>{{ text(project.teacher?.name) || 'TBD' }}</strong>
                        </div>
                        <div class="teacher-item">
                            <span class="meta-label">Email</span>
                            <strong>{{ text(project.teacher?.email) || 'Not provided' }}</strong>
                        </div>
                    </div>
                </section>

                <section class="detail-section poster-section">
                    <div class="section-title-row">
                        <h2>Final Poster & Results</h2>

                        <a
                            v-if="hasPoster"
                            :href="posterUrl"
                            target="_blank"
                            rel="noopener"
                            class="poster-link"
                        >
                            Open in New Tab
                        </a>
                    </div>

                    <div v-if="!hasPoster" class="premium-empty-state">
                        <div class="empty-gradient-box">
                            <div class="empty-icon-wrap">
                                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                                    <polyline points="14 2 14 8 20 8"></polyline>
                                    <line x1="9" y1="15" x2="15" y2="15"></line>
                                </svg>
                            </div>
                            <h3>{{ isChinese ? '项目成果筹备中' : 'Results in Progress' }}</h3>
                            <p>
                                {{ isChinese
                                    ? '抱歉，该项目目前尚未上传最终海报或展示结果。您可以关注项目动态，或稍后再来查看。'
                                    : 'Sorry, the final poster or showcase results for this project haven\'t been uploaded yet. Please stay tuned or check back later.' }}
                            </p>
                        </div>
                    </div>

                    <div v-else class="poster-viewer">
                        <iframe
                            :src="posterUrl"
                            title="Project Poster"
                            class="poster-frame"
                        ></iframe>
                    </div>
                </section>
            </div>

            <div v-if="!isTeacher" class="qa-card">
                <div class="qa-header">
                    <div>
                        <h2>Project Q&A</h2>
                        <p>Ask questions about this project and view teacher replies.</p>
                    </div>
                </div>

                <div class="qa-form">
                    <textarea
                        v-model="newQuestion"
                        placeholder="Ask a question about this project..."
                    ></textarea>

                    <div class="qa-form-actions">
                        <button
                            class="primary-btn"
                            :disabled="submittingQuestion"
                            @click="submitQuestion"
                        >
                            {{ submittingQuestion ? 'Submitting...' : 'Submit Question' }}
                        </button>
                    </div>
                </div>

                <div v-if="qaList.length === 0" class="empty-state">
                    No questions yet.
                </div>

                <div v-else class="qa-list">
                    <div v-for="item in qaList" :key="item.id" class="qa-item">
                        <div class="qa-question">
                            <div class="qa-badge question-badge">Q</div>
                            <div class="qa-content">
                                <p class="qa-text">{{ item.question }}</p>
                                <p class="qa-meta">
                                    Asked by {{ item.studentName || 'Student' }}
                                </p>
                            </div>
                        </div>

                        <div v-if="item.answer" class="qa-answer">
                            <div class="qa-badge answer-badge">A</div>
                            <div class="qa-content">
                                <p class="qa-text">{{ item.answer }}</p>
                                <p class="qa-meta">
                                    Replied by {{ item.teacherName || text(project.teacher?.name) || 'Teacher' }}
                                </p>
                            </div>
                        </div>

                        <div v-else class="qa-pending">
                            Waiting for teacher reply.
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { text, displayList, teacherLine } = useStudentDashboard()

const loading = ref(true)
const project = ref(null)
const qaList = ref([])
const newQuestion = ref('')
const submittingQuestion = ref(false)
const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')
const isTeacher = computed(() => userStore.identity === 'TEACHER')

function projectTags(projectItem) {
    const tags = displayList(projectItem?.tags)
    if (tags.length) {
        return tags.slice(0, 8)
    }
    return displayList(projectItem?.requiredSkills).slice(0, 8)
}

function loadProjectFromSession() {
    const cached = sessionStorage.getItem('current-project-detail')
    if (!cached) {
        return null
    }

    try {
        const parsed = JSON.parse(cached)
        if (parsed?.projectCode === route.params.projectCode) {
            return parsed
        }
        return null
    } catch {
        return null
    }
}

async function fetchProjectDetail() {
    loading.value = true

    const cachedProject = loadProjectFromSession()
    if (cachedProject) {
        project.value = cachedProject
        loading.value = false
        return
    }

    try {
        const response = await api.get(`/flow/student/projects/${route.params.projectCode}`)
        project.value = response.data?.data || response.data || null
    } catch (error) {
        project.value = null
        ElMessage.error(error.response?.data?.message || 'Failed to load project detail.')
    } finally {
        loading.value = false
    }
}

function loadQaFromSession() {
    const key = `project-qa-${route.params.projectCode}`
    const cached = sessionStorage.getItem(key)
    if (!cached) {
        qaList.value = []
        return
    }

    try {
        qaList.value = JSON.parse(cached)
    } catch {
        qaList.value = []
    }
}

function saveQaToSession() {
    const key = `project-qa-${route.params.projectCode}`
    sessionStorage.setItem(key, JSON.stringify(qaList.value))
}

async function fetchProjectQa() {
    try {
        const response = await api.get(`/flow/student/projects/${route.params.projectCode}/questions`)
        qaList.value = response.data?.data || response.data || []
        saveQaToSession()
    } catch {
        loadQaFromSession()
    }
}

async function submitQuestion() {
    const questionText = newQuestion.value.trim()

    if (!questionText) {
        ElMessage.warning('Please enter your question first.')
        return
    }

    submittingQuestion.value = true

    try {
        await api.post(`/flow/student/projects/${route.params.projectCode}/questions`, {
            question: questionText
        })

        ElMessage.success('Question submitted.')
        newQuestion.value = ''
        await fetchProjectQa()
    } catch {
        qaList.value.unshift({
            id: Date.now(),
            question: questionText,
            answer: '',
            studentName: 'You',
            teacherName: ''
        })
        saveQaToSession()
        newQuestion.value = ''
        ElMessage.success('Question saved locally.')
    } finally {
        submittingQuestion.value = false
    }
}

const posterUrl = computed(() => {
    return project.value?.posterUrl || ''
})

const hasPoster = computed(() => {
    return !!posterUrl.value
})

function goBack() {
    router.back()
}

onMounted(async () => {
    await fetchProjectDetail()
    if (!isTeacher.value) {
        await fetchProjectQa()
    }
})
</script>

<style scoped>
.project-detail-page {
    min-height: 100%;
    padding: 4px 0 24px;
}

.state-card,
.detail-card,
.qa-card {
    background: #ffffff;
    border-radius: 24px;
    box-shadow: 0 10px 30px rgba(15, 23, 42, 0.08);
}

.state-card {
    padding: 32px;
}

.detail-wrapper {
    display: flex;
    flex-direction: column;
    gap: 24px;
}

.detail-card,
.qa-card {
    padding: 28px;
}

.detail-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    margin-bottom: 22px;
}

.back-btn,
.primary-btn {
    border: none;
    border-radius: 12px;
    padding: 10px 18px;
    font-size: 14px;
    cursor: pointer;
    transition: 0.2s ease;
}

.back-btn {
    background: #eef2ff;
    color: #243047;
}

.primary-btn {
    background: #ff6767;
    color: #ffffff;
}

.primary-btn:disabled {
    opacity: 0.65;
    cursor: not-allowed;
}

.hero-section {
    display: flex;
    justify-content: space-between;
    gap: 18px;
    margin-bottom: 24px;
}

.hero-left h1 {
    margin: 0 0 10px;
    font-size: 32px;
    line-height: 1.2;
    color: #1f2937;
}

.detail-code {
    margin: 0 0 8px;
    color: #8a8da5;
    font-size: 14px;
}

.teacher-line {
    margin: 0 0 14px;
    color: #5b6475;
    font-size: 15px;
}

.detail-section {
    margin-bottom: 22px;
    padding: 22px;
    border-radius: 18px;
    background: #f9fbff;
}

.detail-section:last-child {
    margin-bottom: 0;
}

.detail-section h2,
.qa-header h2 {
    margin: 0 0 12px;
    font-size: 20px;
    color: #243047;
}

.detail-section p,
.qa-header p {
    color: #4b5563;
    line-height: 1.75;
}

.meta-grid,
.teacher-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 14px;
}

.teacher-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
}

.meta-card,
.teacher-item {
    background: #ffffff;
    border-radius: 14px;
    padding: 16px;
}

.meta-label {
    display: block;
    margin-bottom: 8px;
    color: #8a8da5;
    font-size: 13px;
}

.tag-row {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
}

.tag-row span {
    padding: 8px 14px;
    border-radius: 999px;
    background: #eef2ff;
    color: #4338ca;
    font-size: 14px;
    font-weight: 600;
}

.poster-viewer {
    width: 100%;
    border-radius: 16px;
    overflow: hidden;
    background: #ffffff;
    border: 1px solid #eceff5;
}

.poster-link {
    display: inline-block;
    padding: 8px 14px;
    border-radius: 10px;
    background: #fff1f1;
    color: #ff6767;
    text-decoration: none;
    font-size: 14px;
    font-weight: 600;
}

.poster-frame {
    width: 100%;
    min-height: 720px;
    border: none;
    background: #ffffff;
}

.section-title-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 14px;
    margin-bottom: 16px;
}

.qa-form {
    display: flex;
    flex-direction: column;
    gap: 14px;
    margin-bottom: 18px;
}

.qa-form textarea {
    min-height: 120px;
    resize: vertical;
    border-radius: 16px;
    border: 1px solid #dbe3f0;
    padding: 14px 16px;
    font-size: 14px;
    color: #1f2937;
    background: #f9fbff;
}

.qa-form-actions {
    display: flex;
    justify-content: flex-end;
}

.empty-state,
.qa-pending {
    color: #6b7280;
    font-size: 14px;
}

.qa-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
}

.qa-item {
    border-radius: 18px;
    background: #f9fbff;
    padding: 18px;
}

.qa-question,
.qa-answer {
    display: flex;
    gap: 14px;
    align-items: flex-start;
}

.qa-answer {
    margin-top: 14px;
}

.qa-badge {
    width: 34px;
    height: 34px;
    border-radius: 999px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-weight: 700;
    color: #ffffff;
    flex-shrink: 0;
}

.question-badge {
    background: #6366f1;
}

.answer-badge {
    background: #ff6767;
}

.qa-content {
    flex: 1;
}

.qa-text,
.qa-meta {
    margin: 0;
}

.qa-text {
    color: #1f2937;
    line-height: 1.75;
}

.qa-meta {
    margin-top: 8px;
    color: #6b7280;
    font-size: 13px;
}

.premium-empty-state {
    padding: 8px 0 0;
}

.empty-gradient-box {
    border-radius: 20px;
    padding: 32px 28px;
    text-align: center;
    background: linear-gradient(135deg, #fff8f1 0%, #fff1f2 100%);
    border: 1px solid #fde3e3;
}

.empty-icon-wrap {
    width: 64px;
    height: 64px;
    margin: 0 auto 16px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #ffffff;
    color: #ff6767;
    box-shadow: 0 10px 24px rgba(255, 103, 103, 0.12);
}

.empty-icon-wrap svg {
    width: 28px;
    height: 28px;
}

.empty-gradient-box h3 {
    margin: 0 0 10px;
    color: #1f2937;
}

.empty-gradient-box p {
    margin: 0;
    color: #6b7280;
}

@media (max-width: 900px) {
    .meta-grid,
    .teacher-grid {
        grid-template-columns: 1fr;
    }

    .section-title-row {
        flex-direction: column;
        align-items: flex-start;
    }
}
</style>
