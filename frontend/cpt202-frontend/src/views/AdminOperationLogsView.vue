<template>
  <section class="workspace">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Audit</p>
        <h2>Global operation logs</h2>
        <p class="muted">This view centralizes registration, login, profile updates, and all major admin-side operations.</p>
      </div>
      <el-button plain @click="fetchOperationLogs">Refresh</el-button>
    </section>

    <section class="panel">
      <div v-if="!operationLogs.length" class="empty-card">No operation logs available.</div>
      <div v-else class="table">
        <div class="head">
          <span>User</span>
          <span>Identity</span>
          <span>Action</span>
          <span>Description</span>
          <span>Time</span>
        </div>
        <div v-for="log in operationLogs" :key="log.logId" class="row">
          <span>{{ log.displayName || log.username || '-' }}</span>
          <span>{{ log.identity || '-' }}</span>
          <span>{{ log.actionType }}</span>
          <span>{{ log.description }}</span>
          <span>{{ formatDate(log.createdAt) }}</span>
        </div>
      </div>
    </section>
  </section>
</template>

<script setup>
import { onMounted } from 'vue'
import { useAdminDashboard } from '@/composables/useAdminDashboard'

const { operationLogs, fetchOperationLogs } = useAdminDashboard()

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}

onMounted(fetchOperationLogs)
</script>

<style scoped>
.workspace { display: grid; gap: 18px; }
.hero-card, .panel { border: 1px solid #ebeaf3; border-radius: 24px; background: #fff; padding: 22px; }
.hero-card { display: flex; justify-content: space-between; gap: 16px; }
.eyebrow { margin: 0 0 8px; color: #d16944; font-size: 12px; letter-spacing: 0.12em; text-transform: uppercase; }
h2, p { margin: 0; }
.muted { color: #7d8198; }
.table { display: grid; gap: 12px; }
.head, .row {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr 1fr 2fr 1.2fr;
  gap: 12px;
  align-items: center;
}
.head { color: #7d8198; font-size: 13px; font-weight: 700; }
.row { padding: 16px; border-radius: 18px; background: #f8f9ff; }
.empty-card { padding: 16px; border-radius: 18px; background: #f8f9ff; }
@media (max-width: 960px) {
  .hero-card { flex-direction: column; }
  .head, .row { grid-template-columns: 1fr; }
}
</style>
