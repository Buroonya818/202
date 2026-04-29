<template>
  <section class="page-wrap">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Publish Project</p>
        <h2>Publish Project</h2>
        <p class="muted">Create a project from its own secondary page instead of mixing the form into Applications.</p>
      </div>
      <div class="hero-actions">
        <el-button plain @click="goBack">Back to Applications</el-button>
        <el-button plain @click="resetPublishForm">Reset</el-button>
        <el-button type="primary" @click="submitPublishProject">Publish Project</el-button>
      </div>
    </section>

    <section class="publish-grid">
      <article class="card-panel">
        <h3>Basic Information</h3>

        <div class="form-grid">
          <el-input v-model="publishForm.title" placeholder="Project title" />
          <el-input v-model="publishForm.projectCode" placeholder="Project code" />

          <div class="inline-number-field">
            <label>Project Capacity</label>
            <el-input-number
              v-model="publishForm.capacity"
              :min="1"
              :max="100"
              controls-position="right"
              class="compact-number-input"
            />
          </div>

          <div class="inline-number-field readonly-number-field">
            <label>Offer Limit</label>
            <span class="auto-number-value">{{ publishForm.offerLimit }}</span>
            <small>Max offers allowed to send.</small>
          </div>

          <el-input v-model="publishForm.department" placeholder="Department" />
          <el-input v-model="publishForm.location" placeholder="Location / Online note" />
        </div>

        <div class="field-block">
          <label>Description</label>
          <el-input
            v-model="publishForm.description"
            type="textarea"
            :rows="6"
            placeholder="Describe the project background, target outcomes, expected skills, and interview notes."
          />
        </div>
      </article>

      <article class="card-panel question-panel">
        <div class="card-head-row question-head-row">
          <h3>Additional Questions</h3>
          <el-button plain @click="addAdditionalQuestion">Add Question</el-button>
        </div>

        <div class="question-list">
          <div v-for="(item, index) in publishForm.additionalQuestions" :key="index" class="question-item">
          <el-input
            v-model="publishForm.additionalQuestions[index]"
            type="textarea"
            :autosize="{ minRows: 1 }"
            :placeholder="`Question ${index + 1}`"
            class="question-textarea"
          />
            <el-button text type="danger" @click="removeAdditionalQuestion(index)">Delete</el-button>
          </div>

          <div v-if="!publishForm.additionalQuestions.length" class="empty-lite">
            No additional questions yet.
          </div>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { reactive, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const router = useRouter()
const publishForm = reactive({
  title: '',
  projectCode: '',
  capacity: 1,
  offerLimit: 1,
  department: '',
  location: '',
  description: '',
  additionalQuestions: []
})

watch(
  () => publishForm.capacity,
  (newCapacity) => {
    publishForm.offerLimit = Math.max(1, Math.floor(Number(newCapacity || 1) * 1.2))
  },
  { immediate: true }
)

function addAdditionalQuestion() {
  publishForm.additionalQuestions.push('')
}

function removeAdditionalQuestion(index) {
  publishForm.additionalQuestions.splice(index, 1)
}

function resetPublishForm() {
  publishForm.title = ''
  publishForm.projectCode = ''
  publishForm.capacity = 1
  publishForm.offerLimit = 1
  publishForm.department = ''
  publishForm.location = ''
  publishForm.description = ''
  publishForm.additionalQuestions = []
}

function goBack() {
  router.push('/teacher/applications')
}

async function submitPublishProject() {
  if (!publishForm.title.trim() || !publishForm.projectCode.trim()) {
    ElMessage.warning('Project title and project code are required.')
    return
  }

  try {
    await api.post('/flow/teacher/projects', {
      ...publishForm,
      additionalQuestions: publishForm.additionalQuestions
        .map((item) => item.trim())
        .filter(Boolean)
    })
    ElMessage.success('Project published successfully.')
    router.push({
      name: 'teacher-applications',
      query: { projectCode: publishForm.projectCode.trim() }
    })
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to publish project.')
  }
}
</script>

<style scoped>
.page-wrap {
  display: grid;
  gap: 18px;
}

.hero-card,
.card-panel {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 22px;
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.eyebrow {
  margin: 0 0 8px;
  color: #c98a4b;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

h2,
h3,
p {
  margin: 0;
}

.muted {
  color: #7d8198;
}

.publish-grid {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 18px;
  align-items: stretch;
}

.card-panel {
  display: grid;
  gap: 16px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.field-block {
  display: grid;
  gap: 8px;
}

.field-block label {
  color: #2f312f;
  font-weight: 700;
}

.card-head-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.question-panel {
  align-self: start;
  align-content: start;
  justify-items: stretch;
}

.question-head-row {
  align-items: center;
}

.question-list {
  display: grid;
  gap: 12px;
  max-height: 360px;
  overflow-y: auto;
  padding-right: 6px;
  align-content: start;
}

.question-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  border: 1px solid #ececf2;
  border-radius: 16px;
  padding: 12px;
}

.question-textarea {
  flex: 1;
  min-width: 0;
}

:deep(.question-textarea .el-textarea__inner) {
  resize: vertical;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
}

.question-item .el-button {
  flex-shrink: 0;
  margin-top: 6px;
}

.empty-lite {
  border: 1px dashed #d9cdbd;
  border-radius: 18px;
  padding: 18px;
  background: #faf8f5;
  color: #7d8198;
  text-align: center;
}

.inline-number-field {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 40px;
  padding: 0;
  border: none;
  border-radius: 0;
  background: transparent;
}

.inline-number-field label {
  color: #2f312f;
  font-size: 14px;
  font-weight: 700;
  white-space: nowrap;
}

.compact-number-input {
  flex: 1;
  min-width: 0;
}

.readonly-number-field {
  background: #ffffff;
}

.auto-number-value {
  flex: 1;
  min-width: 0;
  height: 32px;
  padding: 0 11px;
  border-radius: 8px;
  background: #f6f7fb;
  color: #2f312f;
  display: inline-flex;
  align-items: center;
  justify-content: flex-start;
  font-size: 14px;
  font-weight: 700;
}

.readonly-number-field small {
  color: #7d8198;
  font-size: 12px;
  white-space: nowrap;
}

.offer-limit-field {
  align-items: flex-start;
  padding-top: 8px;
  padding-bottom: 8px;
}

.offer-limit-content {
  flex: 1;
  display: grid;
  gap: 4px;
}

:deep(.question-textarea .el-textarea__inner) {
  resize: none;
  overflow: hidden;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
}

.question-panel {
  height: 100%;
  align-self: stretch;
  align-content: start;
}

@media (max-width: 1024px) {
  .publish-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .hero-card,
  .card-head-row,
  .question-item {
    flex-direction: column;
    align-items: stretch;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
