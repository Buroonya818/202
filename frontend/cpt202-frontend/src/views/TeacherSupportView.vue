<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Teacher Support</p>
        <h2>Teaching Q&A and Support Board</h2>
        <p class="muted">Post guidance, review common issues, and report inappropriate content for admin moderation.</p>
      </div>
      <el-button plain @click="fetchPosts">Refresh</el-button>
    </section>

    <section class="composer-card">
      <h3>Create a Q&A post</h3>
      <el-form label-position="top">
        <el-form-item label="Title">
          <el-input v-model="form.title" maxlength="150" />
        </el-form-item>
        <el-form-item label="Content">
          <el-input v-model="form.content" type="textarea" :rows="5" maxlength="1000" show-word-limit />
        </el-form-item>
      </el-form>
      <el-button type="primary" @click="submitPost">Publish post</el-button>
    </section>

    <section class="post-list">
      <article v-for="post in posts" :key="post.postId" class="post-card">
        <div class="top-row">
          <div>
            <h3>{{ post.title }}</h3>
            <p>{{ post.authorDisplayName }} · {{ post.authorIdentity }}</p>
          </div>
          <el-tag :type="post.masked ? 'danger' : 'info'">{{ post.status }}</el-tag>
        </div>
        <p class="content">{{ post.content }}</p>
        <div class="action-row">
          <span class="muted">Reports: {{ post.reportCount }}</span>
          <el-button plain type="danger" @click="reportPost(post)">Report</el-button>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '@/lib/api'

const posts = ref([])
const form = reactive({ title: '', content: '' })

async function fetchPosts() {
  const response = await api.get('/qa/posts')
  posts.value = response.data?.data || []
}

async function submitPost() {
  try {
    const response = await api.post('/qa/posts', form)
    ElMessage.success(response.data?.message || 'Post published.')
    form.title = ''
    form.content = ''
    await fetchPosts()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Post publish failed.')
  }
}

async function reportPost(post) {
  try {
    const reason = await ElMessageBox.prompt('Reason for reporting this content', 'Report post', {
      confirmButtonText: 'Submit',
      cancelButtonText: 'Cancel'
    })
    const response = await api.post(`/qa/posts/${post.postId}/report`, { reason: reason.value })
    ElMessage.success(response.data?.message || 'Post reported.')
    await fetchPosts()
  } catch (error) {
    if (error === 'cancel') return
    ElMessage.error(error.response?.data?.message || 'Report failed.')
  }
}

onMounted(fetchPosts)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .composer-card, .post-card {
  border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px;
}
.hero-card { display: flex; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 8px; color: #c98a4b; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.post-list { display: grid; gap: 16px; }
.post-card { background: #fffaf6; display: grid; gap: 14px; }
.top-row, .action-row { display: flex; justify-content: space-between; gap: 12px; }
.content { line-height: 1.7; color: #30364f; }
@media (max-width: 720px) {
  .hero-card, .top-row, .action-row { flex-direction: column; }
}
</style>
