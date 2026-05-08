<template>
  <section class="project-qa-page">
    <section class="page-header">
      <div>
        <p class="eyebrow">Admin Control</p>
        <h2>Project Q&amp;A</h2>
      </div>
      <el-button :icon="Refresh" plain :loading="loadingProjects" @click="refreshAll">Refresh</el-button>
    </section>

    <section class="qa-toolbar">
      <el-input
        v-model="projectSearch"
        class="project-search"
        :prefix-icon="Search"
        placeholder="Search projects"
        clearable
      />
      <el-select
        v-model="selectedProjectCode"
        class="project-select"
        filterable
        placeholder="Select project"
        :loading="loadingProjects"
      >
        <el-option
          v-for="project in filteredProjects"
          :key="project.projectCode"
          :label="projectLabel(project)"
          :value="project.projectCode"
        />
      </el-select>
    </section>

    <section v-if="selectedProject" class="project-strip">
      <div>
        <p class="strip-label">{{ selectedProject.projectCode }}</p>
        <h3>{{ selectedProject.title }}</h3>
      </div>
      <div class="strip-stats">
        <span>{{ selectedProject.teacherName || 'Unassigned' }}</span>
        <span>{{ selectedProject.questionCount }} Q&amp;A</span>
        <span>{{ selectedProject.hiddenQuestionCount }} hidden</span>
      </div>
    </section>

    <section class="question-panel">
      <el-table
        v-loading="loadingQuestions"
        :data="projectQuestions"
        row-key="id"
        class="qa-table"
        :row-class-name="questionRowClass"
        empty-text="No Q&A records for this project."
      >
        <el-table-column label="Question" min-width="260">
          <template #default="{ row }">
            <p class="question-text">{{ row.question }}</p>
            <p class="meta-line">Asked by {{ row.studentName || 'Student' }}</p>
          </template>
        </el-table-column>
        <el-table-column label="Answer" min-width="260">
          <template #default="{ row }">
            <p v-if="row.answer" class="answer-text">{{ row.answer }}</p>
            <p v-else class="meta-line">Pending teacher answer</p>
            <p v-if="row.teacherName" class="meta-line">Answered by {{ row.teacherName }}</p>
          </template>
        </el-table-column>
        <el-table-column label="Status" width="120">
          <template #default="{ row }">
            <el-tag v-if="row.hidden" type="info" effect="plain">Hidden</el-tag>
            <el-tag v-else type="success" effect="plain">Visible</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Action" width="130" align="right">
          <template #default="{ row }">
            <el-button
              v-if="!row.hidden"
              :icon="Hide"
              type="danger"
              plain
              size="small"
              :loading="hidingQuestionId === row.id"
              @click="hideQuestion(row)"
            >
              Hide
            </el-button>
            <el-button
              v-else
              :icon="View"
              type="success"
              plain
              size="small"
              :loading="unhidingQuestionId === row.id"
              @click="unhideQuestion(row)"
            >
              Restore
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Hide, Refresh, Search, View } from '@element-plus/icons-vue'
import { useAdminDashboard } from './useAdminDashboard'

const {
  qaProjects,
  projectQuestions,
  fetchQaProjects,
  fetchProjectQuestions,
  hideProjectQuestion,
  unhideProjectQuestion
} = useAdminDashboard()

const projectSearch = ref('')
const selectedProjectCode = ref('')
const loadingProjects = ref(false)
const loadingQuestions = ref(false)
const hidingQuestionId = ref(null)
const unhidingQuestionId = ref(null)

const filteredProjects = computed(() => {
  const keyword = projectSearch.value.trim().toLowerCase()
  if (!keyword) return qaProjects.value
  return qaProjects.value.filter((project) => {
    return [project.projectCode, project.title, project.teacherName]
      .filter(Boolean)
      .some((value) => value.toLowerCase().includes(keyword))
  })
})

const selectedProject = computed(() => {
  return qaProjects.value.find((project) => project.projectCode === selectedProjectCode.value) || null
})

watch(qaProjects, (projects) => {
  if (!projects.length) {
    selectedProjectCode.value = ''
    return
  }
  if (!projects.some((project) => project.projectCode === selectedProjectCode.value)) {
    const firstWithQuestions = projects.find((project) => Number(project.questionCount) > 0)
    selectedProjectCode.value = (firstWithQuestions || projects[0]).projectCode
  }
})

watch(selectedProjectCode, async (projectCode) => {
  await loadQuestions(projectCode)
})

function projectLabel(project) {
  const count = Number(project.questionCount || 0)
  return `${project.projectCode} - ${project.title} (${count})`
}

function questionRowClass({ row }) {
  return row.hidden ? 'is-hidden-question' : ''
}

async function refreshAll() {
  loadingProjects.value = true
  try {
    await fetchQaProjects()
    if (selectedProjectCode.value) {
      await loadQuestions(selectedProjectCode.value)
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to load project Q&A.')
  } finally {
    loadingProjects.value = false
  }
}

async function loadQuestions(projectCode) {
  if (!projectCode) return
  loadingQuestions.value = true
  try {
    await fetchProjectQuestions(projectCode)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to load questions.')
  } finally {
    loadingQuestions.value = false
  }
}

async function hideQuestion(question) {
  try {
    await ElMessageBox.confirm(
      'Hide this Q&A item from student and teacher project detail pages?',
      'Hide project Q&A',
      { type: 'warning', confirmButtonText: 'Hide', cancelButtonText: 'Cancel' }
    )
  } catch {
    return
  }

  hidingQuestionId.value = question.id
  try {
    const response = await hideProjectQuestion(selectedProjectCode.value, question.id)
    ElMessage.success(response.data?.message || 'Q&A item hidden.')
    await fetchQaProjects()
    await loadQuestions(selectedProjectCode.value)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to hide Q&A item.')
  } finally {
    hidingQuestionId.value = null
  }
}

async function unhideQuestion(question) {
  unhidingQuestionId.value = question.id
  try {
    const response = await unhideProjectQuestion(selectedProjectCode.value, question.id)
    ElMessage.success(response.data?.message || 'Q&A item restored.')
    await fetchQaProjects()
    await loadQuestions(selectedProjectCode.value)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to restore Q&A item.')
  } finally {
    unhidingQuestionId.value = null
  }
}

onMounted(refreshAll)
</script>

<style scoped>
.project-qa-page {
  display: grid;
  gap: 16px;
}

.page-header,
.qa-toolbar,
.project-strip,
.question-panel {
  border: 1px solid #e8dfd4;
  border-radius: 12px;
  background: #fffdfa;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #2b6f7f;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

h2,
h3,
p {
  margin: 0;
}

h2 {
  color: #22254f;
  font-size: 28px;
}

.qa-toolbar {
  display: grid;
  grid-template-columns: minmax(220px, 320px) minmax(280px, 1fr);
  gap: 12px;
  padding: 16px;
}

.project-select {
  width: 100%;
}

.project-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 18px;
}

.strip-label,
.meta-line,
.read-only-label {
  color: #817a72;
  font-size: 13px;
}

.strip-label {
  margin-bottom: 4px;
  font-weight: 800;
  letter-spacing: 0.04em;
}

.project-strip h3 {
  color: #25284f;
  font-size: 18px;
}

.strip-stats {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}

.strip-stats span {
  border: 1px solid #e4dacd;
  border-radius: 999px;
  padding: 6px 10px;
  color: #4c5364;
  background: #fff;
  font-size: 13px;
  font-weight: 700;
}

.question-panel {
  padding: 8px;
  overflow: hidden;
}

.qa-table {
  width: 100%;
}

.question-text,
.answer-text {
  color: #272a4f;
  line-height: 1.55;
  white-space: pre-wrap;
}

.answer-text {
  color: #344044;
}

.meta-line {
  margin-top: 6px;
}

.read-only-label {
  display: inline-block;
  padding-right: 6px;
}

:deep(.is-hidden-question) {
  color: #8b8f99;
  background: #faf9f7;
}

:deep(.is-hidden-question .question-text),
:deep(.is-hidden-question .answer-text) {
  color: #8b8f99;
}

@media (max-width: 820px) {
  .page-header,
  .project-strip {
    align-items: stretch;
    flex-direction: column;
  }

  .qa-toolbar {
    grid-template-columns: 1fr;
  }

  .strip-stats {
    justify-content: flex-start;
  }
}
</style>
