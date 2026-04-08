<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">PBI 4</p>
        <h2>Flagged Q&amp;A moderation</h2>
        <p class="muted">Reported posts are masked immediately and moved into the moderation queue.</p>
      </div>
      <el-button plain @click="fetchDashboard">Refresh</el-button>
    </section>

    <section v-if="!(dashboard.flaggedPosts || []).length" class="empty-card">
      No flagged posts are waiting for moderation.
    </section>

    <section class="post-list">
      <article v-for="post in dashboard.flaggedPosts || []" :key="post.postId" class="post-card">
        <div class="top-row">
          <div>
            <h3>{{ post.title }}</h3>
            <p>{{ post.authorDisplayName }} · Reports {{ post.reportCount }}</p>
          </div>
          <el-tag type="danger">{{ post.status }}</el-tag>
        </div>

        <el-input v-model="drafts[post.postId].content" type="textarea" :rows="4" />
        <el-input v-model="drafts[post.postId].adminNote" placeholder="Admin note" />

        <div class="action-row">
          <el-button plain @click="submit(post, 'IGNORE')">Ignore</el-button>
          <el-button type="primary" plain @click="submit(post, 'MODIFY')">Modify and save</el-button>
          <el-button type="danger" plain @click="submit(post, 'WITHDRAW')">Withdraw</el-button>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive, watchEffect } from 'vue'
import { ElMessage } from 'element-plus'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const { dashboard, fetchDashboard, moderateQaPost } = useAdminDashboard()
const drafts = reactive({})

watchEffect(() => {
  for (const post of dashboard.value.flaggedPosts || []) {
    if (!drafts[post.postId]) {
      drafts[post.postId] = { content: post.content, adminNote: '' }
    }
  }
})

async function submit(post, action) {
  try {
    const response = await moderateQaPost(post.postId, {
      action,
      content: drafts[post.postId]?.content,
      adminNote: drafts[post.postId]?.adminNote
    })
    ElMessage.success(response.data?.message || 'Moderation saved.')
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Moderation failed.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.workspace, .post-list { display: grid; gap: 18px; }
.hero-card, .post-card, .empty-card { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.hero-card { display: flex; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.post-card { display: grid; gap: 14px; background: #fffaf6; }
.top-row, .action-row { display: flex; justify-content: space-between; gap: 12px; }
.action-row { flex-wrap: wrap; }
@media (max-width: 720px) {
  .hero-card, .top-row, .action-row { flex-direction: column; }
}
</style>
