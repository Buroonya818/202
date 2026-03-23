<template>
  <section class="workspace">
    <div class="panel summary-panel">
      <div>
        <p class="panel-tag">学生端</p>
        <h2>{{ text(dashboard.student?.name) || '学生' }}</h2>
        <p class="muted">
          {{ text(dashboard.student?.department) }} · {{ text(dashboard.student?.major) }} ·
          {{ gradeText(dashboard.student?.grade) }}
        </p>
      </div>

      <div class="summary-grid">
        <div class="summary-card">
          <span>申请总数</span>
          <strong>{{ dashboard.summary?.activeApplicationCount || 0 }}</strong>
        </div>
        <div class="summary-card">
          <span>剩余可申请数</span>
          <strong>{{ dashboard.summary?.remainingSlots || 0 }}</strong>
        </div>
        <div class="summary-card">
          <span>是否已确认录取</span>
          <strong>{{ dashboard.summary?.hasAcceptedOffer ? '已被录取' : '否' }}</strong>
        </div>
        <div class="summary-card">
          <span>滑档状态</span>
          <strong>{{ dashboard.summary?.slided ? '已滑档' : '流程中' }}</strong>
        </div>
      </div>
    </div>

    <div class="content-grid">
      <div class="left-column">
        <div class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-tag">项目检索</p>
              <h3>搜索与志愿填报</h3>
            </div>
            <el-button plain @click="fetchDashboard">刷新</el-button>
          </div>

          <div class="filters">
            <el-input v-model="filters.keyword" placeholder="关键词搜索" clearable @change="fetchDashboard" />
            <el-select v-model="filters.department" placeholder="教师院系" clearable @change="fetchDashboard">
              <el-option v-for="item in displayList(dashboard.departments)" :key="item" :label="item" :value="item" />
            </el-select>
            <el-select v-model="filters.tag" placeholder="项目标签" clearable @change="fetchDashboard">
              <el-option v-for="item in displayList(dashboard.tags)" :key="item" :label="item" :value="item" />
            </el-select>
            <el-select v-model="filters.teacherName" placeholder="教师姓名" clearable @change="fetchDashboard">
              <el-option v-for="item in displayList(dashboard.teacherNames)" :key="item" :label="item" :value="item" />
            </el-select>
            <el-input-number v-model="filters.quota" :min="1" :max="20" placeholder="名额" @change="fetchDashboard" />
          </div>

          <div class="project-list">
            <article v-for="project in dashboard.projects || []" :key="project.projectCode" class="project-card">
              <div class="project-top">
                <div>
                  <h4>{{ text(project.title) }}</h4>
                  <p class="muted">
                    {{ project.projectCode }} · 名额 {{ project.capacity }} · 当前成员 {{ project.currentMembers }}
                  </p>
                </div>
                <el-tag v-if="project.application" :type="statusTag(project.application.status)">
                  {{ statusText(project.application.status) }}
                </el-tag>
              </div>

              <p class="project-desc">{{ text(project.description) }}</p>

              <div class="meta-row">
                <span>教师：{{ text(project.teacher.name) }}</span>
                <span>{{ text(project.teacher.department) }}</span>
              </div>
              <div class="meta-row">
                <span>邮箱：{{ text(project.teacher.email) }}</span>
                <span>电话：{{ text(project.teacher.phone) }}</span>
              </div>

              <div class="tag-row">
                <el-tag v-for="item in displayList(project.tags)" :key="item" effect="plain">{{ item }}</el-tag>
              </div>

              <div class="tag-row skills">
                <el-tag v-for="item in displayList(project.requiredSkills)" :key="item" type="info" effect="plain">
                  {{ item }}
                </el-tag>
              </div>

              <div class="actions-row">
                <el-button
                  type="primary"
                  :disabled="Boolean(project.application) || (dashboard.summary?.remainingSlots || 0) <= 0"
                  @click="openApplyDialog(project)"
                >
                  提交申请
                </el-button>
              </div>
            </article>
          </div>
        </div>
      </div>

      <div class="right-column">
        <div class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-tag">申请追踪</p>
              <h3>我的申请</h3>
            </div>
            <el-button plain type="danger" @click="withdrawAll">一键撤回全部待处理申请</el-button>
          </div>

          <div v-if="!(dashboard.applications || []).length" class="empty-state">你还没有提交任何申请。</div>

          <div v-for="application in dashboard.applications || []" :key="application.applicationId" class="application-card">
            <div class="project-top">
              <div>
                <h4>{{ text(application.projectTitle) }}</h4>
                <p class="muted">{{ text(application.teacherName) }} · {{ formatTime(application.applyTime) }}</p>
              </div>
              <el-tag :type="statusTag(application.status)">{{ statusText(application.status) }}</el-tag>
            </div>

            <p class="muted">使用简历：{{ text(application.selectedResumeUrl) }}</p>
            <p class="cover-letter">申请动机：{{ text(application.coverLetter) }}</p>

            <div v-if="showInterviewBox(application)" class="interview-box">
              <p class="box-title">面试备选时间</p>
              <el-radio-group v-model="selectedInterviewSlots[application.applicationId]">
                <el-radio v-for="slot in displayList(application.interviewSlots)" :key="slot" :label="slot">
                  {{ slot }}
                </el-radio>
              </el-radio-group>
            </div>

            <div v-if="application.interviewAccepted === true && application.selectedInterviewSlot" class="interview-box">
              <p class="box-title">已确认面试时间</p>
              <p>{{ text(application.selectedInterviewSlot) }}</p>
            </div>

            <div v-if="application.interviewAccepted === false" class="interview-box">
              <p class="box-title">面试反馈</p>
              <p>你已拒绝该项目面试。</p>
            </div>

            <div class="actions-wrap">
              <el-button v-if="canWithdraw(application)" plain type="danger" @click="withdrawOne(application.applicationId)">
                撤回申请
              </el-button>
              <el-button v-if="canRespondInterview(application)" type="primary" @click="respondInterview(application.applicationId, true)">
                接受面试
              </el-button>
              <el-button v-if="canRespondInterview(application)" plain @click="respondInterview(application.applicationId, false)">
                拒绝面试
              </el-button>
              <el-button v-if="application.status === 'PROVISIONAL_ACCEPTED'" type="success" @click="decideOffer(application.applicationId, true)">
                接受录取
              </el-button>
              <el-button v-if="application.status === 'PROVISIONAL_ACCEPTED'" plain type="danger" @click="decideOffer(application.applicationId, false)">
                放弃录取
              </el-button>
            </div>

            <p v-if="application.offerExpireAt && application.status === 'PROVISIONAL_ACCEPTED'" class="deadline">
              决策截止时间：{{ formatTime(application.offerExpireAt) }}
            </p>
          </div>
        </div>

        <div class="panel">
          <div class="panel-head">
            <div>
              <p class="panel-tag">最终归档</p>
              <h3>已确认项目</h3>
            </div>
          </div>

          <div v-if="!(dashboard.memberships || []).length" class="empty-state">当前还没有确认录取的项目。</div>
          <div v-for="member in dashboard.memberships || []" :key="member.memberId" class="member-card">
            <strong>{{ text(member.projectTitle) }}</strong>
            <span>{{ roleText(member.role) }} · {{ formatTime(member.joinTime) }}</span>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="applyDialogVisible" width="560px" title="提交项目申请">
      <div v-if="selectedProject" class="dialog-copy">
        <h3>{{ text(selectedProject.title) }}</h3>
        <p class="muted">{{ text(selectedProject.teacher.name) }} · {{ selectedProject.projectCode }}</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="选择简历">
          <el-select v-model="applicationForm.selectedResumeUrl" placeholder="请选择一份简历">
            <el-option
              v-for="resume in displayList(dashboard.student?.resumeLinks)"
              :key="resume"
              :label="resume"
              :value="resume"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="申请动机">
          <el-input v-model="applicationForm.motivation" type="textarea" :rows="5" maxlength="800" show-word-limit />
        </el-form-item>

        <el-form-item>
          <el-switch v-model="applicationForm.groupLeaderRequest" active-text="申请担任组长候选人" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="applyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApplication">确认提交</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const dashboard = ref({})
const submitting = ref(false)
const applyDialogVisible = ref(false)
const selectedProject = ref(null)
const selectedInterviewSlots = reactive({})
const filters = reactive({
  keyword: '',
  department: '',
  tag: '',
  teacherName: '',
  quota: null
})
const applicationForm = reactive({
  selectedResumeUrl: '',
  motivation: '',
  groupLeaderRequest: false
})

async function fetchDashboard() {
  const response = await api.get('/flow/student/dashboard', { params: filters })
  dashboard.value = response.data?.data || {}
}

function openApplyDialog(project) {
  selectedProject.value = project
  applicationForm.selectedResumeUrl = displayList(dashboard.value.student?.resumeLinks)[0] || ''
  applicationForm.motivation = ''
  applicationForm.groupLeaderRequest = false
  applyDialogVisible.value = true
}

async function submitApplication() {
  if (!selectedProject.value) return
  submitting.value = true
  try {
    const response = await api.post('/flow/student/applications', {
      projectCode: selectedProject.value.projectCode,
      selectedResumeUrl: applicationForm.selectedResumeUrl,
      motivation: applicationForm.motivation,
      groupLeaderRequest: applicationForm.groupLeaderRequest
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

async function withdrawOne(applicationId) {
  try {
    const response = await api.post(`/flow/student/applications/${applicationId}/withdraw`)
    ElMessage.success(response.data?.message || '申请已撤回。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '撤回失败。')
  }
}

async function withdrawAll() {
  try {
    const response = await api.post('/flow/student/applications/withdraw-all')
    ElMessage.success(response.data?.message || '待处理申请已全部撤回。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '批量撤回失败。')
  }
}

async function respondInterview(applicationId, accepted) {
  try {
    const response = await api.post(`/flow/student/applications/${applicationId}/interview-response`, {
      accepted,
      selectedSlot: accepted ? selectedInterviewSlots[applicationId] : null
    })
    ElMessage.success(response.data?.message || '面试反馈已提交。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '面试反馈失败。')
  }
}

async function decideOffer(applicationId, accepted) {
  try {
    const response = await api.post(`/flow/student/applications/${applicationId}/offer-response`, { accepted })
    ElMessage.success(response.data?.message || '录取决策已提交。')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '录取决策失败。')
  }
}

function canWithdraw(application) {
  return application.status === 'PENDING' && !application.interviewSlots?.length
}

function canRespondInterview(application) {
  return application.status === 'PENDING' && application.interviewSlots?.length && application.interviewAccepted == null
}

function showInterviewBox(application) {
  return application.status === 'PENDING' && application.interviewSlots?.length && application.interviewAccepted == null
}

function statusText(status) {
  const map = {
    PENDING: 'Pending',
    PROVISIONAL_ACCEPTED: 'Provisional Accepted',
    ACCEPTED: 'Accepted',
    REJECTED: 'Rejected',
    WITHDRAWN: 'Withdrawn'
  }
  return map[status] || status
}

function statusTag(status) {
  if (status === 'ACCEPTED') return 'success'
  if (status === 'PROVISIONAL_ACCEPTED') return 'warning'
  if (['REJECTED', 'WITHDRAWN'].includes(status)) return 'danger'
  return 'info'
}

function roleText(role) {
  return role === 'GROUP_LEADER' ? '组长' : '普通成员'
}

function gradeText(value) {
  const map = {
    FRESHMAN: '大一',
    SOPHOMORE: '大二',
    JUNIOR: '大三',
    SENIOR: '大四',
    GRADUATE: '研究生'
  }
  return map[value] || value || '未填写'
}

function formatTime(value) {
  if (!value) return '-'
  return value.replace('T', ' ')
}

function text(value) {
  if (typeof value !== 'string') return value || ''
  return value.replace(/\\u([0-9a-fA-F]{4})/g, (_, hex) => String.fromCharCode(parseInt(hex, 16)))
}

function displayList(values) {
  return (values || []).map((item) => text(item)).filter(Boolean)
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace {
  padding: 24px;
  color: #0f172a;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.55fr) minmax(320px, 0.95fr);
  gap: 18px;
  margin-top: 18px;
}

.left-column,
.right-column {
  display: grid;
  gap: 18px;
  align-content: start;
}

.panel {
  padding: 22px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  border-radius: 24px;
  background: #fff;
}

.summary-panel {
  background:
    radial-gradient(circle at top right, rgba(14, 165, 233, 0.14), transparent 26%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.98), rgba(240, 249, 255, 0.9));
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.panel-tag,
.panel h2,
.panel h3,
.muted,
.project-card h4,
.deadline,
.project-desc,
.cover-letter {
  margin: 0;
}

.panel-tag {
  color: #0284c7;
  font-size: 0.75rem;
  letter-spacing: 0.12em;
}

.panel h2,
.panel h3 {
  margin-top: 8px;
}

.muted,
.deadline {
  color: #64748b;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.summary-card,
.member-card {
  display: grid;
  gap: 8px;
  padding: 16px;
  border-radius: 18px;
  background: rgba(248, 250, 252, 0.9);
}

.summary-card strong {
  font-size: 1.55rem;
}

.filters {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
}

.project-list,
.application-card {
  display: grid;
  gap: 16px;
}

.project-list {
  margin-top: 18px;
}

.project-card,
.application-card {
  padding: 18px;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 20px;
  background: #fcfdff;
}

.project-top,
.meta-row,
.actions-row,
.actions-wrap {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.project-desc,
.cover-letter {
  margin-top: 12px;
  color: #334155;
  line-height: 1.7;
}

.meta-row,
.tag-row,
.actions-row,
.actions-wrap,
.deadline {
  margin-top: 12px;
}

.meta-row {
  flex-wrap: wrap;
  color: #475569;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skills :deep(.el-tag) {
  color: #475569;
}

.interview-box {
  margin-top: 12px;
  padding: 14px;
  border-radius: 16px;
  background: #f8fafc;
}

.box-title {
  margin: 0 0 10px;
  font-weight: 600;
}

.actions-wrap {
  flex-wrap: wrap;
}

.empty-state {
  padding: 18px;
  border-radius: 18px;
  background: #f8fafc;
  color: #64748b;
}

.dialog-copy {
  margin-bottom: 16px;
}

@media (max-width: 1200px) {
  .content-grid {
    grid-template-columns: 1fr;
  }

  .filters,
  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .workspace {
    padding: 16px;
  }

  .filters,
  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
