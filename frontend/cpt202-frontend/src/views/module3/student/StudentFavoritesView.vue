<template>
  <section :class="{ 'clearing-mode': isSecondRoundMode() }">
    <el-alert
      v-if="isSecondRoundMode()"
      title="征集志愿已开启"
      type="warning"
      description="收藏页现在沿用项目大厅的征集志愿规则。只有进入征集志愿模式后，征集志愿项目标记才会显示。"
      show-icon
      :closable="false"
      class="phase-banner"
    />
    <el-alert
      v-if="hasAcceptedOffer()"
      title="你已确认接受一个 Offer"
      type="info"
      description="根据当前流程，你不能再继续申请其他项目；当前收藏页仅保留浏览、查看详情和管理收藏功能。"
      show-icon
      :closable="false"
      class="phase-banner accepted-banner"
    />

    <section class="page-title">
      <h2>我的收藏</h2>
      <p>这里是项目大厅的收藏筛选视图，卡片、申请入口和模式切换均与大厅保持一致。</p>
    </section>

    <section class="results-header">
      <div>
        <h3>收藏项目</h3>
        <p>当前共收藏 {{ favoriteProjects.length }} 个项目</p>
      </div>
      <p class="usage-copy">{{ applicationUsageText }}</p>
    </section>

    <section v-if="favoriteProjects.length" class="project-grid">
      <div v-for="(project, index) in favoriteProjects" :key="project.projectCode" class="project-card" :class="{ featured: index === 0 }">
        <div class="card-top">
          <div>
            <span v-if="index === 0" class="badge">收藏精选</span>
            <span v-if="isSecondRoundMode() && project.secondRoundProject" class="badge clearing-badge">征集志愿项目</span>
            <h4>{{ text(project.title) }}</h4>
            <p>{{ teacherLine(project.teacher) }}</p>
          </div>
          <button class="heart-btn active" title="取消收藏" @click="toggleFavorite(project)">
            ♥
          </button>
        </div>

        <p class="project-desc">{{ text(project.description) }}</p>

        <div class="tag-row">
          <span v-for="tag in projectTags(project)" :key="tag">{{ tag }}</span>
        </div>

        <div class="meta-grid">
          <div class="meta-item">
            <span class="meta-label">名额</span>
            <strong>{{ project.capacity ?? '-' }} 人</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">导师</span>
            <strong>{{ text(project.teacher?.name) || '待定' }}</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">发布时间</span>
            <strong>{{ formatDate(project.createdAt) }}</strong>
          </div>
        </div>

        <div class="card-actions hall-actions">
          <button class="secondary-btn" @click="toggleFavorite(project)">取消收藏</button>
          <button class="secondary-btn" @click="openDetail(project.projectCode)">查看详情</button>
          <button
            class="primary-btn"
            :disabled="isProjectActionDisabled(project)"
            @click="openApplyDialog(project)"
          >
            {{ projectActionLabel(project) }}
          </button>
        </div>
      </div>
    </section>

    <section v-else class="empty-state">
      <h3>当前还没有收藏项目</h3>
      <p>去项目大厅浏览后，把感兴趣的项目加入收藏即可在这里继续处理。</p>
      <button class="secondary-btn" @click="router.push('/student/hall')">前往项目大厅</button>
    </section>

    <el-dialog v-model="applyDialogVisible" width="560px" title="提交项目申请">
      <el-alert
        v-if="isSecondRoundMode()"
        title="当前为征集志愿申请"
        type="warning"
        description="征集志愿阶段只允许提交 1 个项目，请确认这是你要保留的征集志愿选择。"
        :closable="false"
        show-icon
        class="dialog-banner"
      />

      <div v-if="selectedProject" class="dialog-copy">
        <h3>{{ text(selectedProject.title) }}</h3>
        <p class="muted">{{ teacherLine(selectedProject.teacher) }}</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="选择简历">
          <el-select v-model="applicationForm.selectedResumeUrl" placeholder="请选择一份简历">
            <el-option v-for="resume in resumeOptions()" :key="resume.value" :label="resume.label" :value="resume.value" />
          </el-select>
        </el-form-item>

        <el-form-item label="申请理由">
          <el-input v-model="applicationForm.motivation" type="textarea" :rows="5" />
        </el-form-item>

        <div v-if="applicationForm.questionAnswers.length" class="additional-questions">
          <div v-for="item in applicationForm.questionAnswers" :key="item.questionId" class="question-answer">
            <label>
              {{ item.questionText }}
              <span v-if="item.required" class="required-mark">*</span>
            </label>
            <el-input v-model="item.answerText" type="textarea" :rows="3" maxlength="1000" show-word-limit />
          </div>
        </div>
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
import api from '@/lib/api'
import { useStudentProjects } from '@/composables/useStudentProjects'

const router = useRouter()
const {
  projectsData: dashboard,
  fetchProjects: fetchDashboard,
  text,
  displayList,
  teacherLine,
  formatDate,
  applicationPhase,
  isProfileReady,
  isSecondRoundMode,
  hasAcceptedOffer,
  applicationSlotLimit,
  remainingSlots,
  canSubmitNewApplication
} = useStudentProjects('/browse-projects/student/favorites')

const applyDialogVisible = ref(false)
const selectedProject = ref(null)
const submitting = ref(false)
const applicationForm = reactive({
  selectedResumeUrl: '',
  selectedResumeLabel: '',
  motivation: '',
  groupLeaderRequest: false,
  questionAnswers: []
})

const favoriteProjects = computed(() => (dashboard.value.projects || []).filter((item) => item.favorited))

const applicationUsageText = computed(() => {
  const activeCount = Number(dashboard.value.summary?.activeApplicationCount || 0)
  if (hasAcceptedOffer()) {
    return '你已接受录取，收藏页仅保留查看功能。'
  }
  if (isSecondRoundMode()) {
    return `征集志愿模式：已占用 ${activeCount} / ${applicationSlotLimit()}，剩余 ${remainingSlots()} 个名额。`
  }
  return `普通模式：已占用 ${activeCount} / ${applicationSlotLimit()} 个申请位。`
})

function resumeFileName(url) {
  if (!url) return 'Resume'
  const clean = String(url).split(/[?#]/)[0]
  return clean.split('/').pop() || clean
}

function resumeOptions() {
  const metadata = dashboard.value.student?.resumeMetadata || []
  if (Array.isArray(metadata) && metadata.length) {
    return metadata
      .map((item) => ({
        label: item.label || item.fileName || item.name || resumeFileName(item.url || item.resumeUrl),
        value: item.url || item.resumeUrl
      }))
      .filter((item) => item.value)
  }
  return displayList(dashboard.value.student?.resumeLinks).map((url) => ({
    label: resumeFileName(url),
    value: url
  }))
}

function projectTags(project) {
  const tags = displayList(project.tags).slice(0, 4)
  return tags.length ? tags : displayList(project.requiredSkills).slice(0, 4)
}

function applicationQuestions(project) {
  return Array.isArray(project?.applicationQuestions) ? project.applicationQuestions : []
}

function buildQuestionAnswers(project) {
  return applicationQuestions(project).map((question) => ({
    questionId: question.questionId,
    questionText: question.questionText,
    required: question.required !== false,
    answerText: ''
  }))
}

function hasProjectApplication(project) {
  return !!project?.application && applicationPhase(project.application) !== 'WITHDRAWN'
}

function isProjectApplying(project) {
  return ['SUBMITTED', 'INTERVIEW_INVITED', 'INTERVIEW_CONFIRMED', 'INTERVIEW_DECLINED'].includes(applicationPhase(project?.application))
}

function isProjectLocked(project) {
  return ['REJECTED', 'OFFER_SENT', 'ACCEPTED'].includes(applicationPhase(project?.application))
}

function projectActionLabel(project) {
  const phase = applicationPhase(project?.application)
  if (phase === 'SUBMITTED') return 'View Application'
  if (phase === 'INTERVIEW_INVITED') return 'Interview Invited'
  if (phase === 'INTERVIEW_CONFIRMED') return 'Interview Confirmed'
  if (phase === 'INTERVIEW_DECLINED') return 'Interview Declined'
  if (phase === 'REJECTED') return 'Rejected'
  if (phase === 'OFFER_SENT') return 'Offer Pending'
  if (phase === 'ACCEPTED') return 'Accepted'
  if (!project?.application && hasAcceptedOffer()) return '不可继续申请'
  const status = project?.application?.status
  if (status === 'PENDING') return '查看申请'
  if (status === 'REJECTED') return '已拒绝'
  if (status === 'PROVISIONAL_ACCEPTED') return '待确认Offer'
  if (status === 'ACCEPTED') return '已录取'
  return '立即申请'
}

function isProjectActionDisabled(project) {
  if (isProjectLocked(project)) {
    return true
  }
  return !isProjectApplying(project) && !canSubmitNewApplication()
}

function openDetail(projectCode) {
  router.push({ name: 'student-project-detail', params: { projectCode } })
}

function warnCannotApply() {
  if (hasAcceptedOffer()) {
    ElMessage.warning('你已接受录取，当前不能继续提交新申请。')
    router.push('/student/tracker')
    return
  }

  if (isSecondRoundMode()) {
    ElMessage.warning('当前征集志愿名额已用完，请前往申请页查看现有记录。')
    router.push('/student/tracker')
    return
  }

  ElMessage.warning('当前 5 个普通申请位已占满，请先释放申请位后再继续提交。')
  router.push('/student/tracker')
}

function openApplyDialog(project) {
  if (!isProfileReady()) {
    ElMessage.warning('请先完善个人资料后再申请项目。')
    router.push('/student/profile')
    return
  }

  if (isProjectApplying(project)) {
    router.push('/student/tracker')
    return
  }

  if (isProjectLocked(project)) {
    return
  }

  if (!canSubmitNewApplication()) {
    warnCannotApply()
    return
  }

  selectedProject.value = project
  const firstResume = resumeOptions()[0]
  applicationForm.selectedResumeUrl = firstResume?.value || ''
  applicationForm.selectedResumeLabel = firstResume?.label || ''
  applicationForm.motivation = ''
  applicationForm.groupLeaderRequest = false
  applicationForm.questionAnswers = buildQuestionAnswers(project)
  applyDialogVisible.value = true
}

async function submitApplication() {
  if (!selectedProject.value) return

  submitting.value = true
  try {
    const selectedResume = resumeOptions().find((item) => item.value === applicationForm.selectedResumeUrl)
    const response = await api.post('/browse-projects/student/applications', {
      projectCode: selectedProject.value.projectCode,
      selectedResumeUrl: applicationForm.selectedResumeUrl,
      selectedResumeLabel: selectedResume?.label || resumeFileName(applicationForm.selectedResumeUrl),
      motivation: applicationForm.motivation,
      groupLeaderRequest: applicationForm.groupLeaderRequest,
      questionAnswers: applicationForm.questionAnswers.map((item) => ({
        questionId: item.questionId,
        answerText: item.answerText
      }))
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

async function toggleFavorite(project) {
  try {
    const response = await api.delete(`/browse-projects/student/favorites/${project.projectCode}`)
    ElMessage.success(response.data?.message || '已取消收藏。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '取消收藏失败。')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../../../website_template/student_web/browse-projects.css"></style>
<style scoped>
.dialog-copy {
  margin-bottom: 16px;
}

.dialog-banner {
  margin-bottom: 16px;
}

.additional-questions {
  display: grid;
  gap: 14px;
}

.question-answer {
  display: grid;
  gap: 8px;
}

.question-answer label {
  font-weight: 700;
  color: #3f4050;
}

.required-mark {
  color: #d23f31;
}

.muted {
  color: #8a8da5;
}

.usage-copy {
  color: #7d8198;
  margin: 0;
}

.hall-actions {
  display: flex;
  gap: 8px;
}

.hall-actions > button {
  flex: 1;
}

.heart-btn {
  border: none;
  background: transparent;
  font-size: 24px;
  cursor: pointer;
  color: #ff3b30;
}

.phase-banner {
  margin-bottom: 24px;
  border-radius: 16px;
}

.accepted-banner {
  border-color: #bfd7ff;
  background: #f4f8ff;
}

.clearing-badge {
  background: #fff8e1;
  color: #f57c00;
  border: 1px solid #ffe082;
}

.empty-state {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 24px;
  display: grid;
  gap: 14px;
  justify-items: center;
  text-align: center;
}

.clearing-mode .primary-btn {
  background: #f57c00;
}

.clearing-mode .secondary-btn {
  background: #fff8e1;
  color: #f57c00;
}
</style>
