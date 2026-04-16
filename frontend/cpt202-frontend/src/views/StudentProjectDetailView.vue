<template>
  <section class="detail-page">
    <section class="page-title">
      <h2>{{ text(project?.title) || '项目详情' }}</h2>
      <p>查看项目完整信息，并可直接收藏或申请。</p>
    </section>

    <div v-if="project" class="detail-card">
      <div class="detail-header">
        <div>
          <h3>{{ text(project.title) }}</h3>
          <p>{{ teacherLine(project.teacher) }}</p>
        </div>
        <button class="heart-btn" :class="{ active: project.favorited }" :title="project.favorited ? '已添加到收藏夹' : '添加到收藏夹'" @click="toggleFavorite(project)">
          {{ project.favorited ? '♥' : '♡' }}
        </button>
      </div>

      <p class="detail-desc">{{ text(project.description) }}</p>

      <div class="meta-grid">
        <div class="meta-item">
          <span class="meta-label">截止日期</span>
          <strong>{{ formatDate(project.createdAt) }}</strong>
        </div>
        <div class="meta-item">
          <span class="meta-label">名额</span>
          <strong>{{ project.capacity ?? '-' }} 人</strong>
        </div>
        <div class="meta-item">
          <span class="meta-label">教师</span>
          <strong>{{ text(project.teacher?.name) || '-' }}</strong>
        </div>
      </div>

      <div class="tag-row">
        <span v-for="tag in tags" :key="tag">{{ tag }}</span>
      </div>

      <div class="detail-actions">
        <button class="secondary-btn" @click="toggleFavorite(project)">{{ project.favorited ? '取消收藏' : '收藏项目' }}</button>
        <button class="primary-btn" @click="openApply(project)">{{ project.application ? '查看申请' : '立即申请' }}</button>
      </div>
    </div>

    <el-dialog v-model="applyDialogVisible" width="560px" title="提交项目申请">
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
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const route = useRoute()
const router = useRouter()
const { dashboard, fetchDashboard, text, displayList, teacherLine, formatDate, isProfileReady } = useStudentDashboard()

const applyDialogVisible = ref(false)
const submitting = ref(false)
const applicationForm = reactive({ selectedResumeUrl: '', motivation: '', groupLeaderRequest: false })
const project = computed(() => (dashboard.value.projects || []).find((item) => item.projectCode === route.params.projectCode))
const tags = computed(() => (project.value?.tags || []).length ? project.value.tags : (project.value?.requiredSkills || []))

function openApply(item) {
  if (!isProfileReady()) {
    ElMessage.warning('请先完善基本信息后再申请项目')
    router.push('/student/profile')
    return
  }
  if (item.application) {
    router.push('/student/tracker')
    return
  }
  applicationForm.selectedResumeUrl = displayList(dashboard.value.student?.resumeLinks)[0] || ''
  applicationForm.motivation = ''
  applyDialogVisible.value = true
}

async function submitApplication() {
  if (!project.value) return
  submitting.value = true
  try {
    const response = await api.post('/flow/student/applications', {
      projectCode: project.value.projectCode,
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

async function toggleFavorite(item) {
  try {
    if (item.favorited) {
      const response = await api.delete(`/flow/student/favorites/${item.projectCode}`)
      ElMessage.success(response.data?.message || '已从收藏夹移除')
    } else {
      const response = await api.post(`/flow/student/favorites/${item.projectCode}`)
      ElMessage.success(response.data?.message || '已添加到收藏夹')
    }
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '收藏状态更新失败。')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.detail-page { display: flex; flex-direction: column; gap: 24px; }
.detail-card { background: #fff; border-radius: 24px; padding: 28px; box-shadow: 0 12px 30px rgba(15, 23, 42, 0.08); }
.detail-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 20px; }
.detail-desc { color: #5b6175; line-height: 1.7; }
.meta-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin: 20px 0; }
.meta-item { background: #f8f9ff; border-radius: 16px; padding: 16px; }
.meta-label { display: block; color: #8a8da5; margin-bottom: 6px; }
.tag-row { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 20px; }
.tag-row span { background: #fff1f1; color: #ff6767; padding: 6px 10px; border-radius: 999px; }
.detail-actions { display: flex; gap: 12px; }
.heart-btn { border: none; background: transparent; font-size: 28px; cursor: pointer; color: #999; }
.heart-btn.active { color: #ff3b30; }
</style>
