<template>
  <section class="page-wrap">
    <section class="hero-card">
      <div>
        <p class="eyebrow">Interview</p>
        <h2>Interview</h2>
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

    <section v-else class="interview-layout">
      <section class="interview-left">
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
              <el-input
                v-model="scheduleForm.slots[index]"
                :placeholder="`Time slot ${index + 1}`"
                @change="checkSlotConflict(scheduleForm.slots[index], index)"
              />
              <el-button text type="danger" @click="removeScheduleSlot(index)">Delete</el-button>
            </div>
          </div>
        </article>

        <article class="card-panel selected-candidate-panel">
          <div class="card-head-row">
            <h3>Selected Candidates</h3>
            <span class="candidate-count">{{ targetApplications.length }}</span>
          </div>

          <div class="target-list">
            <div v-for="item in targetApplications" :key="item.applicationId" class="target-item">
              <strong>{{ item.student?.name || 'Anonymous Student' }}</strong>
              <span>{{ item.projectTitle || item.projectCode }}</span>
            </div>
          </div>
        </article>

        <article class="card-panel">
          <h3>Send Invitation</h3>
          <el-button type="primary" @click="submitBatchSchedule">Send Interview Invite</el-button>
        </article>
      </section>

      <section class="interview-right">
        <article class="card-panel calendar-panel">
          <div class="calendar-legend">
            <span><i class="legend-dot existing-dot"></i> Existing interview</span>
            <span><i class="legend-dot draft-dot"></i> Newly added slot</span>
          </div>

          <div class="calendar-scroll">
            <div class="calendar-header">
              <div class="time-header"></div>
              <div v-for="day in weekDays" :key="day.key" class="day-header">
                <strong>{{ day.short }}</strong>
                <span>{{ day.label }}</span>
              </div>
            </div>
            <div
                class="calendar-body"
                @mouseup="finishDragSelection"
                @mouseleave="cancelDragSelection"
            >
              <template v-for="time in timeRows" :key="time">
                <div class="time-label">{{ time }}</div>

                <button
                    v-for="day in weekDays"
                    :key="`${day.key}-${time}`"
                    type="button"
                    class="calendar-cell"
                    :class="{ selecting: isCellInSelection(day.key, time) }"
                    @mousedown.prevent="startDragSelection(day.key, time)"
                    @mouseenter="updateDragSelection(day.key, time)"
                ></button>
              </template>

              <div
                v-for="block in calendarBlocks"
                :key="block.id"
                class="calendar-block"
                :class="block.type === 'existing' ? 'existing-block' : 'draft-block'"
                :style="getBlockStyle(block)"
              >
                <span>{{ block.type === 'existing' ? 'Booked' : 'Draft' }}</span>
                <strong>{{ block.start }} - {{ block.end }}</strong>
              </div>
            </div>
          </div>
        </article>
      </section>
    </section>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '@/lib/api'

const MAX_SCHEDULE_SLOTS = 3

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const dashboard = ref({})
const targetApplications = ref([])
const isDragging = ref(false)
const dragStart = ref(null)
const dragEnd = ref(null)

const scheduleForm = reactive({
  mode: 'online',
  link: '',
  location: '',
  slots: ['', '']
})

const weekDays = [
  { key: 'Monday', short: 'Mon'},
  { key: 'Tuesday', short: 'Tue'},
  { key: 'Wednesday', short: 'Wed'},
  { key: 'Thursday', short: 'Thu'},
  { key: 'Friday', short: 'Fri'},
  { key: 'Saturday', short: 'Sat'},
  { key: 'Sunday', short: 'Sun'}
]

const timeRows = computed(() => {
  const rows = []
  for (let hour = 8; hour <= 20; hour += 1) {
    rows.push(`${String(hour).padStart(2, '0')}:00`)
    rows.push(`${String(hour).padStart(2, '0')}:30`)
  }
  return rows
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

const existingBlocks = computed(() => {
  const selectedIds = new Set(targetApplications.value.map((item) => String(item.applicationId)))
  const applications = dashboard.value.applications || []

  return applications
    .filter((item) => !selectedIds.has(String(item.applicationId)))
    .flatMap((item) => {
      const slots = Array.isArray(item.interviewSlots) ? item.interviewSlots : []
      return slots
        .map((slot, index) => {
          const parsed = parseScheduleSlot(slot)
          if (!parsed) return null

          return {
            id: `existing-${item.applicationId}-${index}`,
            type: 'existing',
            ...parsed
          }
        })
        .filter(Boolean)
    })
})

const draftBlocks = computed(() => {
  return scheduleForm.slots
    .map((slot, index) => {
      const parsed = parseScheduleSlot(slot)
      if (!parsed) return null

      return {
        id: `draft-${index}`,
        type: 'draft',
        ...parsed
      }
    })
    .filter(Boolean)
})

const calendarBlocks = computed(() => {
  return [...existingBlocks.value, ...draftBlocks.value]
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

function parseScheduleSlot(value) {
  const text = normalizeScheduleSlot(value)
  const pattern = /^(Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)\s+(\d{1,2}:\d{2})-(\d{1,2}:\d{2})$/i
  const match = text.match(pattern)

  if (!match) {
    return null
  }

  const day = capitalizeDay(match[1])
  const start = normalizeTime(match[2])
  const end = normalizeTime(match[3])
  const startMinutes = toMinutes(start)
  const endMinutes = toMinutes(end)

  if (endMinutes <= startMinutes) {
    return null
  }

  return {
    day,
    start,
    end,
    startMinutes,
    endMinutes
  }
}

function capitalizeDay(value) {
  const lower = String(value || '').toLowerCase()
  return lower.charAt(0).toUpperCase() + lower.slice(1)
}

function normalizeTime(value) {
  const [hour, minute] = String(value || '').split(':')
  return `${String(Number(hour)).padStart(2, '0')}:${String(Number(minute || 0)).padStart(2, '0')}`
}

function toMinutes(value) {
  const [hour, minute] = String(value || '').split(':').map(Number)
  return hour * 60 + minute
}

function toSlotText(day, start, end) {
  return `${day} ${start}-${end}`
}

function appendEmptySlot() {
  if (scheduleForm.slots.length >= MAX_SCHEDULE_SLOTS) {
    ElMessage.warning(`At most ${MAX_SCHEDULE_SLOTS} time slots are allowed.`)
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

async function fillShortcut(value) {
  const normalizedValue = normalizeScheduleSlot(value)
  const existingSlots = scheduleForm.slots.map(normalizeScheduleSlot).filter(Boolean)

  if (existingSlots.includes(normalizedValue)) {
    ElMessage.warning('Duplicate time slots are not allowed.')
    return
  }

  const parsed = parseScheduleSlot(normalizedValue)
  if (parsed) {
    const canContinue = await confirmIfOverlapped(parsed)
    if (!canContinue) return
  }

  const emptyIndex = scheduleForm.slots.findIndex((item) => !normalizeScheduleSlot(item))
  if (emptyIndex >= 0) {
    scheduleForm.slots[emptyIndex] = normalizedValue
    return
  }

  if (scheduleForm.slots.length >= MAX_SCHEDULE_SLOTS) {
    ElMessage.warning(`At most ${MAX_SCHEDULE_SLOTS} time slots are allowed.`)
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

function startDragSelection(day, time) {
    isDragging.value = true
    dragStart.value = {
        day,
        time
    }
    dragEnd.value = {
        day,
        time
    }
}

function updateDragSelection(day, time) {
    if (!isDragging.value || !dragStart.value) {
        return
    }

    if (day !== dragStart.value.day) {
        return
    }

    dragEnd.value = {
        day,
        time
    }
}

function cancelDragSelection() {
    isDragging.value = false
    dragStart.value = null
    dragEnd.value = null
}

async function finishDragSelection() {
    if (!isDragging.value || !dragStart.value || !dragEnd.value) {
        cancelDragSelection()
        return
    }

    const day = dragStart.value.day
    const startMinutes = toMinutes(dragStart.value.time)
    const endStartMinutes = toMinutes(dragEnd.value.time)

    const minStart = Math.min(startMinutes, endStartMinutes)
    const maxStart = Math.max(startMinutes, endStartMinutes)

    const startTime = minutesToTime(minStart)
    const endTime = minutesToTime(maxStart + 30)
    const slotText = toSlotText(day, startTime, endTime)
    const parsed = parseScheduleSlot(slotText)

    cancelDragSelection()

    if (!parsed) {
        return
    }

    await addSlotTextFromCalendar(slotText, parsed)
}

async function addSlotTextFromCalendar(slotText, parsed) {
    if (
        scheduleForm.slots.length >= MAX_SCHEDULE_SLOTS &&
        !scheduleForm.slots.some((item) => !normalizeScheduleSlot(item))
    ) {
        ElMessage.warning(`At most ${MAX_SCHEDULE_SLOTS} time slots are allowed.`)
        return
    }

    const existingSlots = scheduleForm.slots.map(normalizeScheduleSlot).filter(Boolean)

    if (existingSlots.includes(slotText)) {
        ElMessage.warning('Duplicate time slots are not allowed.')
        return
    }

    const canContinue = await confirmIfOverlapped(parsed)

    if (!canContinue) {
        return
    }

    const emptyIndex = scheduleForm.slots.findIndex((item) => !normalizeScheduleSlot(item))

    if (emptyIndex >= 0) {
        scheduleForm.slots[emptyIndex] = slotText
        return
    }

    scheduleForm.slots.push(slotText)
}

function isCellInSelection(day, time) {
    if (!isDragging.value || !dragStart.value || !dragEnd.value) {
        return false
    }

    if (day !== dragStart.value.day || day !== dragEnd.value.day) {
        return false
    }

    const current = toMinutes(time)
    const start = toMinutes(dragStart.value.time)
    const end = toMinutes(dragEnd.value.time)

    return current >= Math.min(start, end) && current <= Math.max(start, end)
}

function minutesToTime(minutes) {
    return `${String(Math.floor(minutes / 60)).padStart(2, '0')}:${String(minutes % 60).padStart(2, '0')}`
}

async function checkSlotConflict(value, index) {
  const parsed = parseScheduleSlot(value)

  if (!normalizeScheduleSlot(value)) {
    return
  }

  if (!parsed) {
    ElMessage.warning('Please use format like Monday 10:00-10:30.')
    return
  }

  const duplicated = scheduleForm.slots.some((slot, slotIndex) =>
    slotIndex !== index && normalizeScheduleSlot(slot) === normalizeScheduleSlot(value)
  )

  if (duplicated) {
    ElMessage.warning('Duplicate time slots are not allowed.')
    scheduleForm.slots[index] = ''
    return
  }

  const canContinue = await confirmIfOverlapped(parsed)
  if (!canContinue) {
    scheduleForm.slots[index] = ''
  }
}

async function confirmIfOverlapped(targetBlock) {
  const overlapped = existingBlocks.value.some((block) =>
    block.day === targetBlock.day &&
    targetBlock.startMinutes < block.endMinutes &&
    targetBlock.endMinutes > block.startMinutes
  )

  if (!overlapped) {
    return true
  }

  try {
    await ElMessageBox.confirm(
      'This time period already has an interview. Do you still want to add it? This is allowed for group interviews.',
      'Time Conflict',
      {
        confirmButtonText: 'Continue',
        cancelButtonText: 'Cancel',
        type: 'warning'
      }
    )
    return true
  } catch {
    return false
  }
}

function getBlockStyle(block) {
  const dayIndex = weekDays.findIndex((day) => day.key === block.day)
  const timeColWidth = 72
  const startBase = 8 * 60
  const rowHeight = 36
  const totalDays = weekDays.length

  const top = ((block.startMinutes - startBase) / 30) * rowHeight
  const height = Math.max(((block.endMinutes - block.startMinutes) / 30) * rowHeight - 6, 26)

  return {
    left: `calc(${timeColWidth}px + ((100% - ${timeColWidth}px) / ${totalDays}) * ${dayIndex} + 6px)`,
    width: `calc((100% - ${timeColWidth}px) / ${totalDays} - 12px)`,
    top: `${top + 4}px`,
    height: `${height}px`
  }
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
    ElMessage.warning(`At most ${MAX_SCHEDULE_SLOTS} time slots are allowed.`)
    return
  }

  if (validSlots.length < 2) {
    ElMessage.warning('Provide at least two candidate time slots.')
    return
  }

  const invalidSlot = validSlots.find((slot) => !parseScheduleSlot(slot))
  if (invalidSlot) {
    ElMessage.warning('Please use format like Monday 10:00-10:30.')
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
  line-height: 1.6;
}

.interview-layout {
  display: grid;
  grid-template-columns: 360px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.interview-left,
.interview-right {
  display: grid;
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

.target-list {
  max-height: 220px;
  overflow-y: auto;
  padding-right: 4px;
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

.target-item span {
  color: #70778f;
  font-size: 13px;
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

.card-head-row,
.calendar-title-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.candidate-count {
  min-width: 24px;
  height: 24px;
  padding: 0 8px;
  border-radius: 999px;
  background: #fff1f1;
  color: #ff6767;
  display: inline-flex;
  justify-content: center;
  align-items: center;
  font-size: 12px;
  font-weight: 800;
}

.calendar-panel {
  min-height: 650px;
}

.calendar-legend {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  color: #747b91;
  font-size: 13px;
}

.calendar-legend span {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  display: inline-block;
}

.existing-dot {
  background: #6f7df1;
}

.draft-dot {
  background: #23b989;
}

.calendar-scroll {
  overflow-x: auto;
  border: 1px solid #edf0f6;
  border-radius: 18px;
}

.calendar-header {
  display: grid;
  grid-template-columns: 72px repeat(7, minmax(120px, 1fr));
  min-width: 760px;
  background: #fafbff;
  border-bottom: 1px solid #edf0f6;
}

.time-header {
  height: 38px;
  border-right: 1px solid #edf0f6;
}

.day-header {
  min-height: 38px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #31384d;
  border-right: 1px solid #edf0f6;
}

.day-header span {
  color: #8a91a7;
  font-size: 12px;
}

.calendar-body {
  position: relative;
  display: grid;
  grid-template-columns: 72px repeat(7, minmax(120px, 1fr));
  grid-auto-rows: 36px;
  min-width: 760px;
  background: #ffffff;
}

.time-label {
  color: #9ca3b8;
  font-size: 12px;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding-top: 3px;
  border-right: 1px solid #edf0f6;
  border-bottom: 1px solid #f3f4f8;
}

.calendar-cell {
  border: none;
  border-right: 1px solid #edf0f6;
  border-bottom: 1px solid #f3f4f8;
  background: transparent;
  cursor: pointer;
  transition: 0.16s ease;
}

.calendar-cell:hover {
  background: #f8fbff;
}

.calendar-cell.selecting {
    background: rgba(35, 185, 137, 0.16);
    box-shadow: inset 0 0 0 1px rgba(35, 185, 137, 0.28);
}

.calendar-block {
  position: absolute;
  z-index: 2;
  border-radius: 12px;
  padding: 7px 9px;
  display: grid;
  align-content: start;
  gap: 3px;
  overflow: hidden;
  box-sizing: border-box;
  box-shadow: 0 8px 18px rgba(36, 43, 66, 0.1);
  pointer-events: none;
}

.calendar-block span {
  font-size: 12px;
  font-weight: 800;
}

.calendar-block strong {
  font-size: 12px;
  font-weight: 700;
}

.existing-block {
  color: #ffffff;
  background: linear-gradient(135deg, #6f7df1 0%, #5263d8 100%);
}

.draft-block {
  color: #ffffff;
  background: linear-gradient(135deg, #23b989 0%, #13a371 100%);
}

@media (max-width: 1100px) {
  .interview-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .hero-card,
  .card-head-row,
  .target-item,
  .slot-item,
  .calendar-title-row {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
