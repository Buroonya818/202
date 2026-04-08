<template>
  <section>
    <section class="page-title">
      <h2>我的收藏</h2>
      <p>查看已收藏项目、比较选项，并在准备好后快速发起申请。</p>
    </section>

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
      <div class="activity-card">
        <h3>收藏概览</h3>
        <div class="activity-body">
          <p><strong>高匹配：</strong> {{ highMatchCount }}</p>
          <p><strong>可投递：</strong> {{ readyCount }}</p>
          <p><strong>优先关注：</strong> {{ urgentCount }}</p>
          <p><strong>剩余申请数：</strong> {{ dashboard.summary?.remainingSlots || 0 }} / 5</p>
        </div>
        <button class="primary-btn" @click="router.push('/student/hall')">继续比较项目</button>
      </div>
    </section>

    <section class="filter-panel">
      <div class="filter-row">
        <div class="filter-box large-filter">
          <label>关键词</label>
          <input v-model="keyword" type="text" placeholder="按标题、教师或技能搜索">
        </div>
        <div class="filter-box">
          <label>院系</label>
          <select v-model="departmentFilter">
            <option value="">全部院系</option>
            <option v-for="department in displayList(dashboard.departments)" :key="department" :value="department">{{ department }}</option>
          </select>
        </div>
        <div class="filter-box">
          <label>排序方式</label>
          <select v-model="sortBy">
            <option value="match">按匹配度</option>
            <option value="quota">按名额</option>
            <option value="title">按标题</option>
          </select>
        </div>
      </div>
    </section>

    <section class="saved-grid">
      <div v-for="(project, index) in filteredFavorites" :key="project.projectCode" class="saved-card" :class="{ featured: index === 0, 'warning-card': index === filteredFavorites.length - 1 }">
        <div class="card-top">
          <div>
            <span v-if="index === 0" class="badge">最佳匹配</span>
            <span v-else-if="index === filteredFavorites.length - 1" class="warning-badge">建议优先处理</span>
            <h4>{{ text(project.title) }}</h4>
            <p>{{ teacherLine(project.teacher) }}</p>
          </div>
          <button class="save-btn active-save">
            <el-icon><StarFilled /></el-icon>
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
            <span class="meta-label">匹配度</span>
            <strong>{{ matchLevel(project) }}</strong>
          </div>
        </div>

        <div class="card-actions">
          <button class="ghost-btn" @click="removeFavorite(project.projectCode)">移除收藏</button>
          <button class="secondary-btn" @click="router.push('/student/hall')">查看详情</button>
          <button class="primary-btn" @click="router.push('/student/hall')">立即申请</button>
        </div>
      </div>
    </section>

    <section class="bottom-grid">
      <div class="panel">
        <div class="panel-header">
          <h3>快速提醒</h3>
        </div>
        <div class="notes-list">
          <div class="note-item">
            <h4>申请上限提醒</h4>
            <p>当前阶段你还可以再提交 {{ dashboard.summary?.remainingSlots || 0 }} 个申请。</p>
          </div>
          <div class="note-item">
            <h4>推荐说明</h4>
            <p>这里展示的收藏项目仍来自当前开放列表及你的匹配结果。</p>
          </div>
          <div class="note-item">
            <h4>下一步建议</h4>
            <p>建议优先处理高匹配项目，避免名额被占满。</p>
          </div>
        </div>
      </div>

      <div class="panel">
        <div class="panel-header">
          <h3>最近收藏</h3>
        </div>
        <div class="recent-list">
          <div v-for="project in filteredFavorites.slice(0, 3)" :key="project.projectCode" class="recent-item">
            <h4>{{ text(project.title) }}</h4>
            <p>{{ teacherLine(project.teacher) }}</p>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { StarFilled } from '@element-plus/icons-vue'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const router = useRouter()
const { dashboard, fetchDashboard, text, displayList, teacherLine } = useStudentDashboard()

const keyword = ref('')
const departmentFilter = ref('')
const sortBy = ref('match')

const favoriteProjects = computed(() =>
  (dashboard.value.projects || []).filter((item) => item.favorited)
)
const filteredFavorites = computed(() => {
  let list = [...favoriteProjects.value]
  if (keyword.value.trim()) {
    const query = keyword.value.trim().toLowerCase()
    list = list.filter((item) => text(item.title).toLowerCase().includes(query) || teacherLine(item.teacher).toLowerCase().includes(query))
  }
  if (departmentFilter.value) {
    list = list.filter((item) => text(item.teacher?.department) === departmentFilter.value)
  }
  if (sortBy.value === 'quota') list.sort((a, b) => (b.capacity || 0) - (a.capacity || 0))
  if (sortBy.value === 'title') list.sort((a, b) => text(a.title).localeCompare(text(b.title)))
  return list
})
const highMatchCount = computed(() => filteredFavorites.value.filter((item) => projectTags(item).length >= 3).length)
const readyCount = computed(() => filteredFavorites.value.length)
const urgentCount = computed(() => Math.min(filteredFavorites.value.length, 2))

function projectTags(project) {
  return displayList(project.tags).slice(0, 3).length ? displayList(project.tags).slice(0, 3) : displayList(project.requiredSkills).slice(0, 3)
}

function matchLevel(project) {
  return projectTags(project).length >= 3 ? '高' : '中'
}

async function removeFavorite(projectCode) {
  try {
    const response = await api.delete(`/flow/student/favorites/${projectCode}`)
    ElMessage.success(response.data?.message || 'Removed from favourites.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Remove favourite failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped src="../../website_template/student_web/favourites.css"></style>
