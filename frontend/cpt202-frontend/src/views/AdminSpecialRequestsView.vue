<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Exception Queue</p>
        <h2>Student special requests</h2>
        <p class="muted">Review late-entry requests with uploaded evidence and decide whether the student should be injected into the target project application list.</p>
      </div>
      <el-button plain @click="fetchSpecialRequests">Refresh</el-button>
    </section>

    <section v-if="!specialRequests.length" class="empty-card">No special requests submitted.</section>

    <section v-else class="card-grid">
      <article v-for="item in specialRequests" :key="item.specialRequestId" class="panel">
        <div class="panel-head">
          <div>
            <h3>{{ item.studentName }}</h3>
            <p>{{ item.projectTitle }} · {{ item.teacherName }}</p>
          </div>
          <el-tag :type="tagType(item.status)">{{ item.status }}</el-tag>
        </div>

        <div class="meta-grid">
          <div class="meta-card">
            <strong>Department</strong>
            <p>{{ item.studentDepartment || '-' }}</p>
          </div>
          <div class="meta-card">
            <strong>Resume</strong>
            <p>{{ item.selectedResumeUrl }}</p>
          </div>
        </div>

        <div class="reason-box">
          <strong>Reason</strong>
          <p>{{ item.reasonText }}</p>
        </div>

        <img v-if="item.evidenceImageDataUrl" :src="item.evidenceImageDataUrl" alt="evidence" class="evidence-image">

        <el-input
          v-model="decisionDrafts[item.specialRequestId]"
          type="textarea"
          :rows="3"
          maxlength="2000"
          placeholder="Admin decision note"
          :disabled="item.status !== 'PENDING'"
        />

        <div class="action-row">
          <el-button
            type="success"
            :disabled="item.status !== 'PENDING'"
            @click="decide(item.specialRequestId, 'APPROVE')"
          >
            Approve and create application
          </el-button>
          <el-button
            plain
            type="danger"
            :disabled="item.status !== 'PENDING'"
            @click="decide(item.specialRequestId, 'REJECT')"
          >
            Reject
          </el-button>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup>
import { onMounted, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const { specialRequests, fetchSpecialRequests, decideSpecialRequest } = useAdminDashboard()
const decisionDrafts = reactive({})

watch(
  specialRequests,
  (list) => {
    for (const item of list || []) {
      if (!(item.specialRequestId in decisionDrafts)) {
        decisionDrafts[item.specialRequestId] = item.adminDecisionNote || ''
      }
    }
  },
  { immediate: true }
)

function tagType(status) {
  if (status === 'APPROVED') return 'success'
  if (status === 'REJECTED') return 'danger'
  return 'warning'
}

async function decide(requestId, action) {
  try {
    const response = await decideSpecialRequest(requestId, {
      action,
      adminDecisionNote: decisionDrafts[requestId] || ''
    })
    ElMessage.success(response.data?.message || 'Special request processed.')
    await fetchSpecialRequests()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to process special request.')
  }
}

onMounted(fetchSpecialRequests)
</script>

<style scoped>
.workspace, .card-grid { display: grid; gap: 18px; }
.card-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
.hero-card, .panel, .empty-card {
  border: 1px solid #ebeaf3;
  border-radius: 24px;
  background: #fff;
  padding: 22px;
}
.hero-card { display: flex; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, h3, p { margin: 0; }
.muted { color: #7d8198; }
.panel { display: grid; gap: 16px; }
.panel-head, .action-row { display: flex; justify-content: space-between; gap: 12px; align-items: flex-start; }
.meta-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.meta-card, .reason-box, .empty-card {
  border-radius: 18px;
  background: #f8f9ff;
  padding: 16px;
}
.reason-box p { margin-top: 8px; line-height: 1.7; white-space: pre-wrap; }
.evidence-image {
  width: 100%;
  max-height: 260px;
  object-fit: contain;
  border-radius: 18px;
  background: #f8f9ff;
}
@media (max-width: 960px) {
  .hero-card, .panel-head, .action-row { flex-direction: column; }
  .card-grid, .meta-grid { grid-template-columns: 1fr; }
}
</style>
