<template>
  <section class="workspace">
    <section class="hero-card screen-card">
      <div>
        <p class="eyebrow">Real-Time Admin Board</p>
        <h2>Application live status</h2>
        <p class="muted">The board refreshes automatically and aggregates student submissions, admissions, vacancy pressure, special requests, and global risk signals.</p>
      </div>
      <div class="hero-actions">
        <el-button plain @click="downloadCsv">Export CSV</el-button>
        <el-button type="primary" @click="fetchDashboard">Refresh</el-button>
      </div>
    </section>

    <section class="big-grid">
      <article class="big-stat accent-red">
        <span>Submitted Students</span>
        <strong>{{ dashboard.summary?.submittedStudents || 0 }}/{{ dashboard.policy?.studentPopulationTarget || 4000 }}</strong>
        <p>{{ dashboard.summary?.applicationCount || 0 }} total applications currently stored</p>
      </article>
      <article class="big-stat accent-blue">
        <span>Accepted Students</span>
        <strong>{{ dashboard.summary?.acceptedStudents || 0 }}</strong>
        <p>Students with confirmed admission status</p>
      </article>
      <article class="big-stat accent-amber">
        <span>Projects Not Full</span>
        <strong>{{ dashboard.summary?.underfilledProjects || 0 }}</strong>
        <p>Projects still below full capacity</p>
      </article>
      <article class="big-stat accent-ink">
        <span>Pending Special Requests</span>
        <strong>{{ dashboard.summary?.pendingSpecialRequests || 0 }}</strong>
        <p>Admin approvals waiting in the queue</p>
      </article>
    </section>

    <section class="grid two">
      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>Emergency notice publisher</h3>
            <p class="muted">Publishing a new critical notice replaces the previous active notice and forces all signed-in users to acknowledge it.</p>
          </div>
        </div>
        <el-form label-position="top">
          <el-form-item label="Title">
            <el-input v-model="noticeForm.title" maxlength="160" />
          </el-form-item>
          <el-form-item label="Content">
            <el-input v-model="noticeForm.content" type="textarea" :rows="4" maxlength="4000" show-word-limit />
          </el-form-item>
          <div class="inline-form">
            <el-select v-model="noticeForm.severity" placeholder="Severity">
              <el-option label="Critical" value="CRITICAL" />
              <el-option label="Warning" value="WARNING" />
              <el-option label="Info" value="INFO" />
            </el-select>
            <el-date-picker v-model="noticeForm.expiresAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="Optional expiry" />
          </div>
          <div class="action-row">
            <el-button type="primary" @click="publishNotice">Publish notice</el-button>
            <span v-if="dashboard.activeNotice" class="muted">Active: {{ dashboard.activeNotice.title }}</span>
          </div>
        </el-form>
      </article>

      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>CSV export for full projects</h3>
            <p class="muted">Only projects that have reached full capacity are exported.</p>
          </div>
        </div>
        <div v-if="!(dashboard.fullProjects || []).length" class="empty-card">
          No project has reached full capacity yet.
        </div>
        <div v-else class="list">
          <div v-for="project in dashboard.fullProjects || []" :key="project.projectCode" class="list-item">
            <strong>{{ project.title }}</strong>
            <p>{{ project.teacherName }} · {{ project.acceptedStudents }} accepted</p>
          </div>
        </div>
      </article>
    </section>

    <section class="grid two">
      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>Special request queue</h3>
            <p class="muted">Latest student exceptions waiting for admin review.</p>
          </div>
          <el-button text @click="router.push('/admin/special-requests')">Open queue</el-button>
        </div>
        <div v-if="!(dashboard.specialRequests || []).length" class="empty-card">No special requests yet.</div>
        <div v-else class="list">
          <div v-for="item in dashboard.specialRequests || []" :key="item.specialRequestId" class="list-item">
            <strong>{{ item.studentName }}</strong>
            <p>{{ item.projectTitle }} · {{ item.teacherName }}</p>
            <el-tag :type="tagType(item.status)">{{ item.status }}</el-tag>
          </div>
        </div>
      </article>

      <article class="panel">
        <div class="panel-head">
          <div>
            <h3>Global operation logs</h3>
            <p class="muted">Registration, login, profile changes, and admin actions are centralized here.</p>
          </div>
          <el-button text @click="router.push('/admin/logs')">View all</el-button>
        </div>
        <div v-if="!(dashboard.recentLogs || []).length" class="empty-card">No logs available.</div>
        <div v-else class="log-list">
          <div v-for="log in dashboard.recentLogs || []" :key="log.logId" class="log-item">
            <strong>{{ log.description }}</strong>
            <p>{{ log.displayName || '-' }} · {{ log.actionType }} · {{ formatDate(log.createdAt) }}</p>
          </div>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const router = useRouter()
const { dashboard, fetchDashboard, publishEmergencyNotice, exportFullProjectsCsv } = useAdminDashboard()

const noticeForm = reactive({
  title: '',
  content: '',
  severity: 'CRITICAL',
  expiresAt: ''
})

let timerId = null

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

function tagType(status) {
  if (status === 'APPROVED') return 'success'
  if (status === 'REJECTED') return 'danger'
  return 'warning'
}

async function publishNotice() {
  try {
    const response = await publishEmergencyNotice({
      title: noticeForm.title,
      content: noticeForm.content,
      severity: noticeForm.severity,
      expiresAt: noticeForm.expiresAt || null
    })
    ElMessage.success(response.data?.message || 'Emergency notice published.')
    noticeForm.title = ''
    noticeForm.content = ''
    noticeForm.severity = 'CRITICAL'
    noticeForm.expiresAt = ''
    await fetchDashboard()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to publish notice.')
  }
}

async function downloadCsv() {
  try {
    const response = await exportFullProjectsCsv()
    const blob = new Blob([response.data], { type: 'text/csv;charset=utf-8;' })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'accepted-students-full-projects.csv'
    link.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('CSV exported.')
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'CSV export failed.')
  }
}

onMounted(async () => {
  await fetchDashboard()
  timerId = window.setInterval(fetchDashboard, 20000)
})

onBeforeUnmount(() => {
  if (timerId) window.clearInterval(timerId)
})
</script>

<style scoped>
.workspace, .grid { display: grid; gap: 18px; }
.grid.two { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.hero-card, .panel, .big-stat {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 22px;
}
.screen-card {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  background:
    radial-gradient(circle at top left, rgba(217, 105, 68, 0.18), transparent 32%),
    linear-gradient(135deg, #fff8f1 0%, #ffffff 70%);
}
.hero-actions, .action-row, .inline-form {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.big-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}
.big-stat {
  display: grid;
  gap: 10px;
  min-height: 170px;
}
.big-stat strong {
  font-size: 34px;
  line-height: 1.1;
}
.accent-red { background: linear-gradient(180deg, #fff1ec, #fff); color: #8a2f1f; }
.accent-blue { background: linear-gradient(180deg, #eef5ff, #fff); color: #234b8f; }
.accent-amber { background: linear-gradient(180deg, #fff7e8, #fff); color: #946315; }
.accent-ink { background: linear-gradient(180deg, #f3f1ff, #fff); color: #413d82; }
.panel-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  margin-bottom: 16px;
}
.list, .log-list {
  display: grid;
  gap: 12px;
}
.list-item, .log-item, .empty-card {
  border-radius: 18px;
  background: #f8f9ff;
  padding: 16px;
  display: grid;
  gap: 6px;
}
@media (max-width: 1100px) {
  .big-grid, .grid.two { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 720px) {
  .screen-card, .panel-head { flex-direction: column; }
  .big-grid, .grid.two { grid-template-columns: 1fr; }
}
</style>
