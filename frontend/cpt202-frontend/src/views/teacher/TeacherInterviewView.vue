<template>
  <section class="page-wrap">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Interview</p>
        <h2>Interview</h2>
        <p class="muted">Schedule interviews from a dedicated secondary page instead of embedding the flow inside Applications.</p>
      </div>
      <el-button plain @click="goBack">Back</el-button>
    </section>

    <section v-if="loading" class="state-card">
      <p>Loading interview targets...</p>
    </section>

    <section v-else-if="!targetApplications.length" class="state-card">
      <p>No selected applications were found for scheduling.</p>
      <el-button type="primary" @click="goBack">Back to Applications</el-button>
    </section>

    <section v-else class="schedule-grid">
      <article class="card-panel">
        <h3>Selected Candidates</h3>
        <div class="target-list">
          <div v-for="item in targetApplications" :key="item.applicationId" class="target-item">
            <strong>{{ item.student?.name || 'Anonymous Student' }}</strong>
            <span>{{ item.projectTitle || item.projectCode }}</span>
          </div>
        </div>
      </article>

      <article class="card-panel">
        <h3>Meeting Mode</h3>

        <div class="mode-switch">
          <button
            type="button"
            class="schedule-mode-btn"
            :class="{ active: scheduleForm.mode === 'online' }"
            @click="scheduleForm.mode = 'online'"
          >
            Online
          </button>
          <button
            type="button"
            class="schedule-mode-btn"
            :class="{ active: scheduleForm.mode === 'offline' }"
            @click="scheduleForm.mode = 'offline'"
          >
            Offline
          </button>
        </div>

        <el-input
          v-if="scheduleForm.mode === 'online'"
          v-model="scheduleForm.link"
          placeholder="Meeting link"
        />

        <el-input
          v-else
          v-model="scheduleForm.location"
          placeholder="Location / Room"
        />
      </article>

      <article class="card-panel">
        <div class="card-head-row">
          <h3>Candidate Time Slots</h3>
          <el-button plain @click="appendEmptySlot">Add Slot</el-button>
        </div>

        <div class="slot-shortcuts">
          <button type="button" class="shortcut-btn" @click="fillShortcut('Friday 14:00-14:30')">
            Friday 14:00
          </button>
          <button type="button" class="shortcut-btn" @click="fillShortcut('Monday 10:00-10:45')">
            Monday 10:00
          </button>
          <button type="button" class="shortcut-btn" @click="fillShortcut('Wednesday 15:00-15:30')">
            Wednesday 15:00
          </button>
        </div>

        <div class="slot-list">
          <div v-for="(slot, index) in scheduleForm.slots" :key="index" class="slot-item">
            <el-input v-model="scheduleForm.slots[index]" :placeholder="`Time slot ${index + 1}`" />
            <el-button text type="danger" @click="removeScheduleSlot(index)">Delete</el-button>
          </div>
        </div>
      </article>

      <article class="card-panel">
        <h3>Send Invitation</h3>
        <p class="muted">Each selected student will receive the same set of candidate time slots for confirmation.</p>
        <el-button type="primary" @click="submitBatchSchedule">Send Interview Invite</el-button>
      </article>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/lib/api'

const MAX_SCHEDULE_SLOTS = 5

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const dashboard = ref({})
const targetApplications = ref([])
const scheduleForm = reactive({
  mode: 'online',
  link: '',
  location: '',
  slots: ['', '']
})

const parsedApplicationIds = computed(() => {
  const rawIds = typeof route.query.applicationIds === 'string'
    ? route.query.applicationIds.split(',')
    : Array.isArray(route.query.applicationIds)
      ? route.query.applicationIds.flatMap((item) => String(item).split(','))
      : []
  const singleId = route.query.applicationId ? [String(route.query.applicationId)] : []
  return [...new Set([...rawIds, ...singleId].map((item) => String(item).trim()).filter(Boolean))]
})

const activeProjectCode = computed(() => {
  if (typeof route.query.projectCode === 'string' && route.query.projectCode.trim()) {
    return route.query.projectCode.trim()
  }
  return targetApplications.value[0]?.projectCode || ''
})

function resetScheduleForm() {
  scheduleForm.mode = 'online'
  scheduleForm.link = ''
  scheduleForm.location = ''
  scheduleForm.slots = ['', '']
}

function normalizeScheduleSlot(value) {
  return String(value || '').trim()
}

function appendEmptySlot() {
  if (scheduleForm.slots.length >= MAX_SCHEDULE_SLOTS) {
    ElMessage.warning('At most 5 time slots are allowed.')
    return
  }
  scheduleForm.slots.push('')
}

function removeScheduleSlot(index) {
  if (scheduleForm.slots.length <= 1) {
    ElMessage.warning('Keep at least one slot.')
    return
  }
  scheduleForm.slots.splice(index, 1)
}

function fillShortcut(value) {
  const normalizedValue = normalizeScheduleSlot(value)
  const existingSlots = scheduleForm.slots.map(normalizeScheduleSlot).filter(Boolean)
  if (existingSlots.includes(normalizedValue)) {
    ElMessage.warning('Duplicate time slots are not allowed.')
    return
  }

  const emptyIndex = scheduleForm.slots.findIndex((item) => !normalizeScheduleSlot(item))
  if (emptyIndex >= 0) {
    scheduleForm.slots[emptyIndex] = normalizedValue
    return
  }

  if (scheduleForm.slots.length >= MAX_SCHEDULE_SLOTS) {
    ElMessage.warning('At most 5 time slots are allowed.')
    return
  }

  scheduleForm.slots.push(normalizedValue)
}

function prefillFromFirstTarget() {
  const firstTarget = targetApplications.value[0]
  if (!firstTarget) {
    resetScheduleForm()
    return
  }

  scheduleForm.mode = firstTarget.interviewMode || 'online'
  scheduleForm.link = scheduleForm.mode === 'online' ? (firstTarget.interviewLocationOrLink || '') : ''
  scheduleForm.location = scheduleForm.mode === 'offline' ? (firstTarget.interviewLocationOrLink || '') : ''
  scheduleForm.slots = firstTarget.interviewSlots?.length ? [...firstTarget.interviewSlots] : ['', '']
}

async function fetchDashboard() {
  loading.value = true
  try {
    const response = await api.get('/flow/teacher/dashboard')
    dashboard.value = response.data?.data || {}
    targetApplications.value = (dashboard.value.applications || []).filter((item) =>
      parsedApplicationIds.value.includes(String(item.applicationId))
    )
    prefillFromFirstTarget()
  } catch (error) {
    dashboard.value = {}
    targetApplications.value = []
    ElMessage.error(error.response?.data?.message || 'Failed to load interview targets.')
  } finally {
    loading.value = false
  }
}

function goBack() {
  if (route.query.returnTarget === 'candidate' && targetApplications.value.length === 1) {
    router.push({
      name: 'teacher-application-candidate',
      params: { applicationId: String(targetApplications.value[0].applicationId) },
      query: activeProjectCode.value ? { projectCode: activeProjectCode.value } : {}
    })
    return
  }

  router.push({
    name: 'teacher-applications',
    query: activeProjectCode.value ? { projectCode: activeProjectCode.value } : {}
  })
}

async function submitBatchSchedule() {
  const validSlots = scheduleForm.slots.map(normalizeScheduleSlot).filter(Boolean)
  const uniqueSlots = [...new Set(validSlots)]
  const locationOrLink = normalizeScheduleSlot(
    scheduleForm.mode === 'online' ? scheduleForm.link : scheduleForm.location
  )

  if (!targetApplications.value.length) {
    ElMessage.warning('No applications are selected for scheduling.')
    return
  }

  if (validSlots.length !== uniqueSlots.length) {
    ElMessage.warning('Duplicate time slots are not allowed.')
    return
  }

  if (validSlots.length > MAX_SCHEDULE_SLOTS) {
    ElMessage.warning('At most 5 time slots are allowed.')
    return
  }

  if (validSlots.length < 2) {
    ElMessage.warning('Provide at least two candidate time slots.')
    return
  }

  if (scheduleForm.mode === 'online' && !locationOrLink) {
    ElMessage.warning('Online interviews require a meeting link.')
    return
  }

  if (scheduleForm.mode === 'offline' && !locationOrLink) {
    ElMessage.warning('Offline interviews require a location.')
    return
  }

  try {
    await api.post('/flow/teacher/schedule', {
      applicationIds: targetApplications.value.map((item) => item.applicationId),
      mode: scheduleForm.mode,
      locationOrLink,
      slots: uniqueSlots
    })
    ElMessage.success('Interview invitation sent successfully.')
    goBack()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to send interview invitation.')
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.page-wrap {
  display: grid;
  gap: 18px;
}

.hero-card,
.card-panel,
.state-card {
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

.schedule-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.card-panel {
  display: grid;
  gap: 16px;
}

.target-list,
.slot-list {
  display: grid;
  gap: 12px;
}

.target-item,
.slot-item {
  display: flex;
  gap: 12px;
  align-items: center;
  border: 1px solid #ececf2;
  border-radius: 16px;
  padding: 12px;
}

.target-item {
  display: grid;
}

.mode-switch,
.slot-shortcuts {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.schedule-mode-btn,
.shortcut-btn {
  border: none;
  border-radius: 999px;
  padding: 10px 18px;
  background: #f6f7fb;
  color: #5a6478;
  font-weight: 700;
  cursor: pointer;
  transition: 0.2s ease;
}

.schedule-mode-btn.active {
  background: #fff1f1;
  color: #ff6767;
}

.card-head-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

@media (max-width: 980px) {
  .schedule-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .hero-card,
  .card-head-row,
  .target-item,
  .slot-item {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
