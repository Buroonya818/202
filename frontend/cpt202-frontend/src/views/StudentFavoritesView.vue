<template>
  <section>
    <section class="overview-grid">
      <div class="stat-card soft-peach">
        <h3>收藏项目数</h3>
        <div class="stat-number">{{ favoriteProjects.length }}</div>
        <p>来自当前推荐列表的收藏项目</p>
      </div>
      <div class="stat-card soft-blue">
        <h3>高匹配项目</h3>
        <div class="stat-number">{{ highMatchCount }}</div>
        <p>与你当前标签较匹配的项目</p>
      </div>
      <div class="stat-card soft-pink">
        <h3>建议优先处理</h3>
        <div class="stat-number">{{ urgentCount }}</div>
        <p>建议尽快比较和投递的项目</p>
      </div>
    </section>

    <section class="saved-grid">
      <div v-for="(project, index) in filteredFavorites" :key="project.projectCode" class="saved-card" :class="{ featured: index === 0 }">
        <div class="card-top">
          <div>
            <span v-if="index === 0" class="badge">最佳匹配</span>
            <h4>{{ text(project.title) }}</h4>
            <p>{{ teacherLine(project.teacher) }}</p>
          </div>
          <button class="heart-btn active" title="已添加到收藏夹" @click="removeFavorite(project.projectCode)">♥</button>
        </div>

        <p class="project-desc">{{ text(project.description) }}</p>

        <div class="meta-grid">
          <div class="meta-item">
            <span class="meta-label">截止日期</span>
            <strong>{{ formatDate(project.createdAt) }}</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">教师</span>
            <strong>{{ text(project.teacher.name) || '待定' }}</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">匹配度</span>
            <strong>{{ matchLevel(project) }}</strong>
          </div>
        </div>

        <div class="card-actions">
          <button class="ghost-btn" @click="removeFavorite(project.projectCode)">移除收藏</button>
          <button class="secondary-btn" @click="router.push({ name: 'student-project-detail', params: { projectCode: project.projectCode } })">查看详情</button>
          <button class="primary-btn" @click="openApply(project)">{{ project.application ? '查看申请' : '立即申请' }}</button>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const router = useRouter()
const { dashboard, fetchDashboard, text, teacherLine, formatDate } = useStudentDashboard()

const favoriteProjects = computed(() => (dashboard.value.projects || []).filter((item) => item.favorited))
const filteredFavorites = computed(() => [...favoriteProjects.value])
const highMatchCount = computed(() => filteredFavorites.value.filter((item) => (item.tags || []).length >= 3).length)
const urgentCount = computed(() => Math.min(filteredFavorites.value.length, 2))

function matchLevel(project) {
  return (project.tags || []).length >= 3 ? '高' : '中'
}

function openApply(project) {
  if (project.application) {
    router.push('/student/tracker')
    return
  }
  router.push('/student/hall')
}

async function removeFavorite(projectCode) {
  try {
    const response = await api.delete(`/flow/student/favorites/${projectCode}`)
    ElMessage.success(response.data?.message || '已从收藏夹移除')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Remove favourite failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../website_template/student_web/favourites.css"></style>
<style scoped>
.heart-btn {
  border: none;
  background: transparent;
  font-size: 24px;
  cursor: pointer;
  color: #ff3b30;
}
</style>
