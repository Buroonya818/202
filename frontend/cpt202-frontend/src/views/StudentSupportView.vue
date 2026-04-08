<template>
  <section>
    <section class="page-title">
      <h2>Support & Q&amp;A</h2>
      <p>Ask questions, review community answers, and anonymously report inappropriate content.</p>
    </section>

    <section class="overview-grid">
      <div class="stat-card soft-peach">
        <h3>Public Posts</h3>
        <div class="stat-number">{{ posts.length }}</div>
        <p>Visible discussion threads across student and teacher users</p>
      </div>
      <div class="stat-card soft-blue">
        <h3>Masked Posts</h3>
        <div class="stat-number">{{ maskedCount }}</div>
        <p>Reported content removed from public view pending moderation</p>
      </div>
      <div class="stat-card soft-pink">
        <h3>Support Window</h3>
        <div class="stat-number">24h</div>
        <p>Admin moderation target for flagged posts</p>
      </div>
      <div class="activity-card">
        <h3>Need Help?</h3>
        <div class="activity-body">
          <p><strong>Email:</strong> support@projex.edu</p>
          <p><strong>Second Round:</strong> {{ dashboard.policy?.secondRoundEnabled ? 'Now open for vacancy projects' : 'Not started yet' }}</p>
          <p><strong>Blind Recruiting:</strong> {{ dashboard.policy?.blindRecruiting ? 'Enabled' : 'Disabled' }}</p>
        </div>
        <button class="primary-btn" @click="scrollToComposer">Ask a Question</button>
      </div>
    </section>

    <section class="middle-grid">
      <div class="panel">
        <div class="panel-header">
          <div>
            <h3>Ask a New Question</h3>
            <p>Posts are public. Reports are anonymous.</p>
          </div>
        </div>

        <div ref="composerRef" class="support-form">
          <div class="form-group">
            <label>Title</label>
            <input v-model="form.title" type="text" maxlength="150" placeholder="Summarize your question">
          </div>
          <div class="form-group full-width">
            <label>Content</label>
            <textarea v-model="form.content" rows="6" maxlength="1000" placeholder="Describe your question or issue clearly..."></textarea>
          </div>
          <div class="form-actions">
            <button class="secondary-btn" @click="resetForm">Clear</button>
            <button class="primary-btn" @click="submitPost">Publish</button>
          </div>
        </div>
      </div>

      <div class="panel side-panel">
        <div class="panel-header">
          <div>
            <h3>Quick Links</h3>
            <p>Helpful shortcuts</p>
          </div>
        </div>
        <div class="quick-links">
          <a class="quick-link-card" href="#" @click.prevent="router.push('/student/tracker')">
            <div><h4>My Applications</h4><p>Review status and interview responses</p></div>
          </a>
          <a class="quick-link-card" href="#" @click.prevent="router.push('/student/offer')">
            <div><h4>Offers Center</h4><p>Respond to active offers before deadlines</p></div>
          </a>
          <a class="quick-link-card" href="#" @click.prevent="router.push('/student/profile')">
            <div><h4>Profile & Resume</h4><p>Improve the information teachers can review</p></div>
          </a>
        </div>
      </div>
    </section>

    <section class="panel">
      <div class="panel-header">
        <div>
          <h3>Community Q&amp;A Board</h3>
          <p>Reported posts are masked immediately and sent to the admin moderation queue.</p>
        </div>
        <button class="secondary-btn" @click="fetchPosts">Refresh</button>
      </div>

      <div class="ticket-list">
        <div v-for="post in posts" :key="post.postId" class="ticket-item qa-item">
          <div class="ticket-top">
            <div>
              <h4>{{ post.title }}</h4>
              <p>{{ post.authorDisplayName }} · {{ post.authorIdentity }} · {{ formatDate(post.updatedAt) }}</p>
            </div>
            <span class="status" :class="post.masked ? 'pending' : 'resolved'">{{ post.status }}</span>
          </div>
          <p>{{ post.content }}</p>
          <div class="qa-actions">
            <span>Reports: {{ post.reportCount }}</span>
            <button class="secondary-btn" @click="reportPost(post)">Report</button>
          </div>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '@/lib/api'
import { useStudentDashboard } from '@/composables/useStudentDashboard'

const router = useRouter()
const composerRef = ref(null)
const posts = ref([])
const form = reactive({ title: '', content: '' })
const { dashboard, fetchDashboard } = useStudentDashboard()
const maskedCount = computed(() => posts.value.filter((post) => post.masked).length)

async function fetchPosts() {
  const response = await api.get('/qa/posts')
  posts.value = response.data?.data || []
}

async function submitPost() {
  try {
    const response = await api.post('/qa/posts', form)
    ElMessage.success(response.data?.message || 'Question published.')
    resetForm()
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

function resetForm() {
  form.title = ''
  form.content = ''
}

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

function scrollToComposer() {
  composerRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

onMounted(async () => {
  await Promise.all([fetchDashboard(), fetchPosts()])
})
</script>

<style scoped src="../../website_template/student_web/support.css"></style>
<style scoped>
.qa-item p {
  color: #70748d;
  line-height: 1.7;
}

.qa-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
}
</style>
