<template>
  <section class="project-detail-page">
    <div v-if="loading" class="state-card">
      <p>Loading project details...</p>
    </div>

    <div v-else-if="!project" class="state-card">
      <p>Project not found.</p>
      <button class="back-btn" @click="goBack">Back</button>
    </div>

    <div v-else class="detail-wrapper">
      <div class="detail-card">
        <div class="detail-header">
          <button class="back-btn" @click="goBack">Back</button>
        </div>

        <section class="hero-section">
          <div class="hero-left">
            <p class="detail-code">Project Code: {{ project.projectCode || '-' }}</p>
            <h1>{{ text(project.title) || 'Untitled Project' }}</h1>
            <p class="teacher-line">{{ teacherLine(project.teacher) || 'Teacher information unavailable' }}</p>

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
            <h2>Final Poster &amp; Results</h2>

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
              <h3>{{ posterEmptyTitle }}</h3>
              <p>{{ posterEmptyText }}</p>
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

      <div class="qa-card">
        <div class="qa-header">
          <div>
            <h2>Project Q&amp;A</h2>
            <p>{{ qaIntroText }}</p>
          </div>
        </div>

        <div v-if="canAskQuestion" class="qa-form">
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
          {{ emptyQuestionText }}
        </div>

        <div v-else class="qa-list">
          <div v-for="item in qaList" :key="item.id" class="qa-item">
            <div class="qa-question">
              <div class="qa-badge question-badge">Q</div>
              <div class="qa-content">
                <p class="qa-text">{{ item.question }}</p>
                <p class="qa-meta">
                  Asked by {{ item.studentName || 'Student' }}
                  <span v-if="item.createdAt"> | {{ formatDateTime(item.createdAt) }}</span>
                </p>
              </div>
            </div>

            <div v-if="item.answer" class="qa-answer">
              <div class="qa-badge answer-badge">A</div>
              <div class="qa-content">
                <p class="qa-text">{{ item.answer }}</p>
                <p class="qa-meta">
                  Replied by {{ item.teacherName || text(project.teacher?.name) || 'Teacher' }}
                  <span v-if="item.answeredAt"> | {{ formatDateTime(item.answeredAt) }}</span>
                </p>
              </div>
            </div>

            <div v-else-if="isTeacher" class="teacher-answer-form">
              <textarea
                v-model="answerDrafts[item.id]"
                placeholder="Write your answer to this question..."
              ></textarea>

              <div class="qa-form-actions">
                <button
                  class="primary-btn"
                  :disabled="!!submittingAnswers[item.id]"
                  @click="submitAnswer(item)"
                >
                  {{ submittingAnswers[item.id] ? 'Submitting...' : 'Submit Answer' }}
                </button>
              </div>
            </div>

            <div v-else class="qa-pending">
              {{ pendingAnswerText }}
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { text, displayList, teacherLine, formatDateTime } = useStudentDashboard()

const loading = ref(true)
const project = ref(null)
const qaList = ref([])
const newQuestion = ref('')
const submittingQuestion = ref(false)
const answerDrafts = reactive({})
const submittingAnswers = reactive({})

const isChinese = computed(() => userStore.preferredLanguage === 'CHINESE')
const currentIdentity = computed(() => userStore.identity || readStoredIdentity())
const isTeacher = computed(() => currentIdentity.value === 'TEACHER')
const canAskQuestion = computed(() => currentIdentity.value === 'STUDENT')

const posterEmptyTitle = computed(() => (
  isChinese.value ? '\u6210\u679c\u4ecd\u5728\u6574\u7406\u4e2d' : 'Results in Progress'
))

const posterEmptyText = computed(() => (
  isChinese.value
    ? '\u8be5\u9879\u76ee\u6682\u672a\u4e0a\u4f20\u6700\u7ec8\u6d77\u62a5\u6216\u5c55\u793a\u7ed3\u679c\uff0c\u8bf7\u7a0d\u540e\u518d\u56de\u6765\u67e5\u770b\u3002'
    : "This project has not uploaded a final poster or showcase result yet. Please check again later."
))

const qaIntroText = computed(() => {
  if (isTeacher.value) {
    return isChinese.value
      ? '\u6559\u5e08\u89c6\u56fe\u53ea\u7528\u4e8e\u56de\u7b54\u5b66\u751f\u95ee\u9898\uff0c\u4e0d\u80fd\u5728\u8fd9\u91cc\u53d1\u8d77\u63d0\u95ee\u3002'
      : 'Teacher view is answer-only. You can reply to student questions here.'
  }

  return isChinese.value
    ? '\u5b66\u751f\u89c6\u56fe\u53ea\u80fd\u63d0\u95ee\uff0c\u5e76\u67e5\u770b\u6559\u5e08\u56de\u590d\u3002'
    : 'Student view lets you ask questions and read teacher replies.'
})

const emptyQuestionText = computed(() => (
  isChinese.value ? '\u6682\u65f6\u8fd8\u6ca1\u6709\u95ee\u9898\u3002' : 'No questions yet.'
))

const pendingAnswerText = computed(() => (
  isChinese.value ? '\u7b49\u5f85\u6559\u5e08\u56de\u590d\u3002' : 'Waiting for teacher reply.'
))

const posterUrl = computed(() => project.value?.posterUrl || '')
const hasPoster = computed(() => !!posterUrl.value)

function readStoredIdentity() {
  try {
    return JSON.parse(localStorage.getItem('user-info') || '{}')?.identity || ''
  } catch {
    return ''
  }
}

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
    return parsed?.projectCode === route.params.projectCode ? parsed : null
  } catch {
    return null
  }
}

function saveProjectToSession(projectData) {
  sessionStorage.setItem('current-project-detail', JSON.stringify(projectData))
}

async function fetchProjectDetail() {
  const cachedProject = loadProjectFromSession()
  project.value = cachedProject
  loading.value = !cachedProject

  try {
    const response = await api.get(`/flow/student/projects/${route.params.projectCode}`)
    project.value = response.data?.data || response.data || null
    if (project.value) {
      saveProjectToSession(project.value)
    }
  } catch (error) {
    if (!project.value) {
      project.value = null
      ElMessage.error(error.response?.data?.message || 'Failed to load project detail.')
    }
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

function primeAnswerDrafts() {
  if (!isTeacher.value) {
    return
  }

  qaList.value.forEach((item) => {
    if (!item.answer && typeof answerDrafts[item.id] !== 'string') {
      answerDrafts[item.id] = ''
    }
  })
}

async function fetchProjectQa() {
  try {
    const response = await api.get(`/flow/student/projects/${route.params.projectCode}/questions`)
    qaList.value = response.data?.data || response.data || []
    saveQaToSession()
  } catch {
    loadQaFromSession()
  } finally {
    primeAnswerDrafts()
  }
}

async function submitQuestion() {
  if (!canAskQuestion.value) {
    return
  }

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
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to submit question.')
  } finally {
    submittingQuestion.value = false
  }
}

async function submitAnswer(item) {
  if (!isTeacher.value || !item?.id) {
    return
  }

  const answerText = (answerDrafts[item.id] || '').trim()
  if (!answerText) {
    ElMessage.warning('Please enter your answer first.')
    return
  }

  submittingAnswers[item.id] = true

  try {
    await api.post(`/flow/teacher/projects/${route.params.projectCode}/questions/${item.id}/answer`, {
      answer: answerText
    })

    ElMessage.success('Answer submitted.')
    answerDrafts[item.id] = ''
    await fetchProjectQa()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to submit answer.')
  } finally {
    submittingAnswers[item.id] = false
  }
}

function goBack() {
  const fallback = isTeacher.value ? '/teacher/browse-projects' : '/student/hall'
  if (window.history.length > 1) {
    router.back()
    return
  }
  router.push(fallback)
}

onMounted(async () => {
  await fetchProjectDetail()
  await fetchProjectQa()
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

.qa-form,
.teacher-answer-form {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-bottom: 18px;
}

.qa-form textarea,
.teacher-answer-form textarea {
  min-height: 120px;
  resize: vertical;
  border-radius: 16px;
  border: 1px solid #dbe3f0;
  padding: 14px 16px;
  font-size: 14px;
  color: #1f2937;
  background: #f9fbff;
}

.teacher-answer-form {
  margin-top: 14px;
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
