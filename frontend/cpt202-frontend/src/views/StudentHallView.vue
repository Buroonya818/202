<template>
  <section>
    <section class="page-title">
      <h2>项目大厅</h2>
      <p>浏览开放项目，按兴趣筛选，并直接收藏合适的项目。</p>
    </section>

    <section class="filter-panel">
      <div class="filter-row">
        <div class="filter-box large-filter">
          <label>关键词</label>
          <input v-model="filters.keyword" type="text" placeholder="例如：AI、医疗、Web 平台">
        </div>

        <div class="filter-box">
          <label>院系</label>
          <select v-model="filters.department">
            <option value="">全部院系</option>
            <option v-for="department in displayList(dashboard.departments)" :key="department" :value="department">{{ department }}</option>
          </select>
        </div>

        <div class="filter-box">
          <label>技能标签</label>
          <select v-model="filters.tag">
            <option value="">全部技能</option>
            <option v-for="tag in displayList(dashboard.tags)" :key="tag" :value="tag">{{ tag }}</option>
          </select>
        </div>

        <div class="filter-box">
          <label>状态</label>
          <select v-model="filters.status">
            <option value="all">全部</option>
            <option value="applied">已申请</option>
            <option value="open">仅未申请</option>
          </select>
        </div>
      </div>

      <div class="filter-actions">
        <button class="secondary-btn" @click="resetFilters">重置筛选</button>
        <button class="primary-btn" @click="fetchDashboard(apiFilters)">搜索项目</button>
      </div>
    </section>

    <section class="results-header">
      <div>
        <h3>开放项目列表</h3>
        <p>当前显示 {{ filteredProjects.length }} / {{ (dashboard.projects || []).length }} 个项目</p>
        <p v-if="dashboard.summary?.slided && dashboard.policy?.secondRoundEnabled" class="second-round-tip">
          你当前处于滑档后的二轮征集阶段。这里只展示已批准开放二轮的缺额项目，且你最多只能再提交 1 个志愿。
        </p>
      </div>

      <div class="sort-box">
        <label for="sort">排序方式</label>
        <select id="sort" v-model="sortBy">
          <option value="recommended">推荐排序</option>
          <option value="quota">按名额</option>
          <option value="title">按标题</option>
        </select>
      </div>
    </section>

    <section class="project-grid">
      <div v-for="(project, index) in sortedProjects" :key="project.projectCode" class="project-card" :class="{ featured: index === 0 }">
        <div class="card-top">
          <div>
            <span v-if="index === 0" class="badge">推荐</span>
            <span v-if="project.secondRoundProject" class="badge second-round-badge">二轮</span>
            <h4>{{ text(project.title) }}</h4>
            <p>{{ teacherLine(project.teacher) }}</p>
          </div>
          <button class="save-btn" :class="{ active: project.favorited }" @click="toggleFavorite(project)">
            <el-icon><component :is="project.favorited ? StarFilled : Star" /></el-icon>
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
            <span class="meta-label">教师</span>
            <strong>{{ text(project.teacher.name) || '待定' }}</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">匹配标签</span>
            <strong>{{ projectTags(project).length }} 个</strong>
          </div>
        </div>

        <div class="card-actions" style="display: flex; gap: 8px;">
          <button class="secondary-btn" style="flex:1;" @click="toggleFavorite(project)">{{ project.favorited ? '取消收藏' : '收藏' }}</button>
          <button class="secondary-btn" style="flex:1;" @click="openDetails(project)">查看详情</button>
          <button class="primary-btn" style="flex:1;" @click="openApplyDialog(project)">{{ project.application ? '申请进度' : '立即申请' }}</button>
        </div>
      </div>
    </section>

    <section class="pagination-row">
      <button class="page-btn active-page">1</button>
    </section>

    <el-dialog v-model="applyDialogVisible" width="560px" title="提交项目申请">
      <div v-if="selectedProject" class="dialog-copy">
        <h3>{{ text(selectedProject.title) }}</h3>
        <p class="muted">{{ teacherLine(selectedProject.teacher) }}</p>
      </div>
      <el-form label-position="top">
        <el-form-item label="选择简历">
          <el-select v-model="applicationForm.selectedResumeUrl" placeholder="请选择一份简历">
            <el-option v-for="resume in displayList(dashboard.student?.resumeLinks)" :key="resume" :label="resume" :value="resume" />
          </el-select>
        </el-form-item>
        <el-form-item label="申请理由">
          <el-input v-model="applicationForm.motivation" type="textarea" :rows="5" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Star, StarFilled } from '@element-plus/icons-vue'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const router = useRouter()
const { dashboard, fetchDashboard, text, displayList, teacherLine } = useStudentDashboard()

const sortBy = ref('recommended')
const applyDialogVisible = ref(false)
const selectedProject = ref(null)
const submitting = ref(false)
const filters = reactive({
  keyword: '',
  department: '',
  tag: '',
  status: 'all'
})
const applicationForm = reactive({
  selectedResumeUrl: '',
  motivation: '',
  groupLeaderRequest: false
})

const apiFilters = computed(() => ({
  keyword: filters.keyword,
  department: filters.department,
  tag: filters.tag
}))

const filteredProjects = computed(() =>
  (dashboard.value.projects || []).filter((project) => {
    if (filters.status === 'applied' && !project.application) return false
    if (filters.status === 'open' && project.application) return false
    return true
  })
)

const sortedProjects = computed(() => {
  const list = [...filteredProjects.value]
  if (sortBy.value === 'quota') return list.sort((a, b) => (b.capacity || 0) - (a.capacity || 0))
  if (sortBy.value === 'title') return list.sort((a, b) => text(a.title).localeCompare(text(b.title)))
  return list
})

function projectTags(project) {
  return displayList(project.tags).slice(0, 4).length ? displayList(project.tags).slice(0, 4) : displayList(project.requiredSkills).slice(0, 4)
}

function resetFilters() {
  filters.keyword = ''
  filters.department = ''
  filters.tag = ''
  filters.status = 'all'
  fetchDashboard()
}

function openDetails(project) {
  ElMessage.info('Detail page is currently under construction.')
}

function openApplyDialog(project) {
  if (project.application) {
    router.push('/student/tracker')
    return
  }
  selectedProject.value = project
  applicationForm.selectedResumeUrl = displayList(dashboard.value.student?.resumeLinks)[0] || ''
  applicationForm.motivation = ''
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
    await fetchDashboard(apiFilters.value)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '申请提交失败。')
  } finally {
    submitting.value = false
  }
}

async function toggleFavorite(project) {
  try {
    if (project.favorited) {
      const response = await api.delete(`/flow/student/favorites/${project.projectCode}`)
      ElMessage.success(response.data?.message || '已取消收藏。')
    } else {
      const response = await api.post(`/flow/student/favorites/${project.projectCode}`)
      ElMessage.success(response.data?.message || '已加入收藏。')
    }
    await fetchDashboard(apiFilters.value)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '收藏状态更新失败。')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../website_template/student_web/browse-projects.css"></style>
<style scoped>
.dialog-copy {
  margin-bottom: 16px;
}

.muted {
  color: #8a8da5;
}

.second-round-tip {
  margin-top: 8px;
  color: #bf6f24;
}

.second-round-badge {
  margin-left: 8px;
  background: #fff3e2;
  color: #bf6f24;
}

.save-btn.active {
  background: #fff1f1;
  color: #ff6767;
}
</style>
