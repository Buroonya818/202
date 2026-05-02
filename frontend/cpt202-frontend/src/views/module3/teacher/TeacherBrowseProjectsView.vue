<template>
  <section>
    <section class="page-title">
      <h2>Browse Projects</h2>
      <p>Browse the same open-project layout used by students. Teacher details stay answer-only for project Q&amp;A.</p>
    </section>

    <section class="filter-panel">
      <div class="filter-row">
        <div class="filter-box large-filter">
          <label>Keyword</label>
          <input
            v-model="filters.keyword"
            type="text"
            placeholder="Search by title, description, teacher, or skill"
            @keyup.enter="loadProjects()"
          >
        </div>

        <div class="filter-box">
          <label>Department</label>
          <select v-model="filters.department">
            <option value="">All Departments</option>
            <option
              v-for="department in displayList(dashboard.departments)"
              :key="department"
              :value="department"
            >
              {{ department }}
            </option>
          </select>
        </div>

        <div class="filter-box">
          <label>Tag</label>
          <select v-model="filters.tag">
            <option value="">All Tags</option>
            <option
              v-for="tag in displayList(dashboard.tags)"
              :key="tag"
              :value="tag"
            >
              {{ tag }}
            </option>
          </select>
        </div>
      </div>

      <div class="filter-actions">
        <button class="secondary-btn" @click="resetFilters">Reset Filters</button>
        <button class="primary-btn" @click="loadProjects()">Refresh Projects</button>
      </div>
    </section>

    <section class="results-header">
      <div>
        <h3>Available Projects</h3>
        <p>
          {{ filteredProjects.length }} of {{ (dashboard.projects || []).length }} project(s) visible
        </p>
      </div>
      <p class="usage-copy">Open a project detail page to read and answer student questions.</p>
    </section>

    <section v-if="loading" class="state-card">
      <p>Loading projects...</p>
    </section>

    <section v-else-if="errorMessage" class="state-card warning-card">
      <h3>Browse Projects failed to load</h3>
      <p>{{ errorMessage }}</p>
    </section>

    <section v-else-if="!filteredProjects.length" class="state-card">
      <p>No open projects are currently available.</p>
    </section>

    <section v-else class="project-grid">
      <div
        v-for="(project, index) in filteredProjects"
        :key="project.projectCode"
        class="project-card"
        :class="{ featured: index === 0 }"
      >
        <div class="card-top">
          <div>
            <span v-if="index === 0" class="badge">Featured</span>
            <h4>{{ text(project.title) || 'Untitled Project' }}</h4>
            <p>{{ teacherLine(project.teacher) || 'Teacher information unavailable' }}</p>
          </div>
        </div>

        <p class="project-desc">{{ text(project.description) || 'No description available.' }}</p>

        <div class="tag-row">
          <span v-for="tag in projectTags(project)" :key="tag">{{ tag }}</span>
          <span v-if="projectTags(project).length === 0">No tags</span>
        </div>

        <div class="meta-grid">
          <div class="meta-item">
            <span class="meta-label">Capacity</span>
            <strong>{{ project.capacity ?? '-' }} Students</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">Supervisor</span>
            <strong>{{ text(project.teacher?.name) || 'TBD' }}</strong>
          </div>
          <div class="meta-item">
            <span class="meta-label">Posted On</span>
            <strong>{{ formatDate(project.createdAt) }}</strong>
          </div>
        </div>

        <div class="card-actions hall-actions single-action">
          <button class="primary-btn" @click="openDetail(project)">
            View Details &amp; Answer Q&amp;A
          </button>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useStudentProjects } from '@/composables/useStudentProjects'

const router = useRouter()
const loading = ref(false)
const errorMessage = ref('')
const filters = reactive({
  keyword: '',
  department: '',
  tag: ''
})

const {
  projectsData: dashboard,
  fetchProjects,
  text,
  displayList,
  teacherLine,
  formatDate
} = useStudentProjects('/browse-projects/teacher/projects')

const apiFilters = computed(() => ({
  keyword: filters.keyword || undefined,
  department: filters.department || undefined,
  tag: filters.tag || undefined
}))

const filteredProjects = computed(() => dashboard.value.projects || [])

function projectTags(project) {
  const tags = displayList(project?.tags).slice(0, 4)
  return tags.length ? tags : displayList(project?.requiredSkills).slice(0, 4)
}

async function loadProjects(params = apiFilters.value) {
  loading.value = true
  errorMessage.value = ''

  try {
    await fetchProjects(params)
  } catch (error) {
    errorMessage.value = error.response?.data?.message || 'Failed to load teacher browse projects.'
    ElMessage.error(errorMessage.value)
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.keyword = ''
  filters.department = ''
  filters.tag = ''
  loadProjects()
}

function openDetail(project) {
  if (project?.projectCode) {
    sessionStorage.setItem('current-project-detail', JSON.stringify(project))
    router.push({ name: 'teacher-project-detail', params: { projectCode: project.projectCode } })
  }
}

onMounted(() => {
  loadProjects()
})
</script>

<style scoped src="../../../../website_template/student_web/browse-projects.css"></style>
<style scoped>
.usage-copy {
  color: #7d8198;
  margin: 0;
}

.state-card {
  border-radius: 22px;
  border: 1px solid #ece4d8;
  background: #fffdf9;
  padding: 24px;
  color: #5f5a54;
}

.warning-card {
  background: linear-gradient(180deg, #fff8ef 0%, #fffdf9 100%);
}

.single-action > button {
  width: 100%;
}
</style>
