<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <h2>Support, Q&A, and special requests</h2>
        <p class="muted">Students can ask public questions, report inappropriate posts, and submit exception requests with local evidence images when special circumstances affect deadlines.</p>
      </div>
      <el-button plain @click="refreshAll">Refresh</el-button>
    </section>

    <section class="grid two">
      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>Public Q&A</h3>
            <p class="muted">Question publishing and reporting are rate limited to block abuse.</p>
          </div>
        </div>

        <el-form label-position="top">
          <el-form-item label="Title">
            <el-input v-model="qaForm.title" maxlength="150" />
          </el-form-item>
          <el-form-item label="Content">
            <el-input v-model="qaForm.content" type="textarea" :rows="4" maxlength="1000" show-word-limit />
          </el-form-item>
          <el-button type="primary" @click="submitPost">Publish question</el-button>
        </el-form>

        <div class="list">
          <div v-for="post in posts" :key="post.postId" class="list-item">
            <strong>{{ post.title }}</strong>
            <p>{{ post.authorDisplayName }} · {{ formatDate(post.updatedAt) }}</p>
            <p>{{ post.content }}</p>
            <div class="row between">
              <span>Reports: {{ post.reportCount }}</span>
              <el-button plain type="danger" @click="reportPost(post)">Report</el-button>
            </div>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>Special request submission</h3>
            <p class="muted">For issues such as illness or network failure, upload a local image as evidence and ask admin for manual entry to the project application list.</p>
          </div>
        </div>

        <el-form label-position="top">
          <el-form-item label="Target project">
            <el-select v-model="specialForm.projectCode" filterable placeholder="Select project">
              <el-option
                v-for="project in dashboard.projects || []"
                :key="project.projectCode"
                :label="project.title"
                :value="project.projectCode"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="Resume">
            <el-select v-model="specialForm.selectedResumeUrl" filterable placeholder="Select resume">
              <el-option
                v-for="resume in displayList(dashboard.student?.resumeLinks)"
                :key="resume"
                :label="resume"
                :value="resume"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="Reason">
            <el-input v-model="specialForm.reasonText" type="textarea" :rows="5" maxlength="4000" show-word-limit />
          </el-form-item>
          <el-form-item label="Evidence image">
            <input type="file" accept="image/*" @change="onFileChange">
            <img v-if="specialForm.evidenceImageDataUrl" :src="specialForm.evidenceImageDataUrl" alt="evidence preview" class="preview-image">
          </el-form-item>
          <el-button type="primary" @click="submitSpecialRequest">Submit special request</el-button>
        </el-form>
      </article>
    </section>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>My special requests</h3>
          <p class="muted">Admin decisions will appear here, and approved requests will create a project application automatically.</p>
        </div>
      </div>
      <div v-if="!specialRequests.length" class="empty-card">No special requests submitted yet.</div>
      <div v-else class="card-grid">
        <div v-for="item in specialRequests" :key="item.specialRequestId" class="list-item">
          <strong>{{ item.projectTitle }}</strong>
          <p>{{ item.teacherName }} · {{ item.status }}</p>
          <p>{{ item.reasonText }}</p>
          <p v-if="item.adminDecisionNote"><strong>Admin note:</strong> {{ item.adminDecisionNote }}</p>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const posts = ref([])
const specialRequests = ref([])
const qaForm = reactive({ title: '', content: '' })
const specialForm = reactive({
  projectCode: '',
  selectedResumeUrl: '',
  reasonText: '',
  evidenceImageDataUrl: ''
})
const { dashboard, fetchDashboard, displayList } = useStudentDashboard()

async function fetchPosts() {
  const response = await api.get('/qa/posts')
  posts.value = response.data?.data || []
}

async function fetchSpecialRequests() {
  const response = await api.get('/flow/student/special-requests')
  specialRequests.value = response.data?.data || []
}

async function refreshAll() {
  await Promise.all([fetchDashboard(), fetchPosts(), fetchSpecialRequests()])
}

async function submitPost() {
  try {
    const response = await api.post('/qa/posts', qaForm)
    ElMessage.success(response.data?.message || 'Question published.')
    qaForm.title = ''
    qaForm.content = ''
    await fetchPosts()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to publish question.')
  }
}

async function reportPost(post) {
  try {
    const result = await ElMessageBox.prompt('Describe the issue briefly', 'Report post', {
      confirmButtonText: 'Submit',
      cancelButtonText: 'Cancel'
    })
    const response = await api.post(`/qa/posts/${post.postId}/report`, { reason: result.value })
    ElMessage.success(response.data?.message || 'Post reported.')
    await fetchPosts()
  } catch (error) {
    if (error === 'cancel') return
    ElMessage.error(error.response?.data?.message || 'Failed to report post.')
  }
}

async function submitSpecialRequest() {
  try {
    const response = await api.post('/flow/student/special-requests', {
      projectCode: specialForm.projectCode,
      selectedResumeUrl: specialForm.selectedResumeUrl,
      reasonText: specialForm.reasonText,
      evidenceImageDataUrl: specialForm.evidenceImageDataUrl || null
    })
    ElMessage.success(response.data?.message || 'Special request submitted.')
    specialForm.projectCode = ''
    specialForm.selectedResumeUrl = displayList(dashboard.value.student?.resumeLinks)[0] || ''
    specialForm.reasonText = ''
    specialForm.evidenceImageDataUrl = ''
    await fetchSpecialRequests()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to submit special request.')
  }
}

function onFileChange(event) {
  const [file] = event.target.files || []
  if (!file) {
    specialForm.evidenceImageDataUrl = ''
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    specialForm.evidenceImageDataUrl = String(reader.result || '')
  }
  reader.readAsDataURL(file)
}

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

onMounted(async () => {
  await refreshAll()
  specialForm.selectedResumeUrl = displayList(dashboard.value.student?.resumeLinks)[0] || ''
})
</script>

<style scoped>
.workspace, .grid, .list, .card-grid { display: grid; gap: 18px; }
.grid.two { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.hero-card, .panel, .list-item, .empty-card {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 22px;
}
.hero-card { display: flex; justify-content: space-between; gap: 16px; align-items: flex-start; }
.panel { display: grid; gap: 16px; }
.panel-head, .row.between { display: flex; justify-content: space-between; gap: 12px; align-items: center; }
.muted { color: #7d8198; }
h2, h3, p { margin: 0; }
.list-item { background: #fffaf6; display: grid; gap: 8px; }
.card-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.preview-image {
  margin-top: 12px;
  max-width: 100%;
  max-height: 220px;
  object-fit: contain;
  border-radius: 16px;
  background: #f8f9ff;
}
@media (max-width: 960px) {
  .hero-card, .panel-head, .row.between { flex-direction: column; align-items: flex-start; }
  .grid.two, .card-grid { grid-template-columns: 1fr; }
}
</style>
