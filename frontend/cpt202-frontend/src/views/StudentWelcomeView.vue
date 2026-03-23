<template>
  <section class="module4">
    <div class="head">
      <div>
        <p class="eyebrow">Module 4</p>
        <h2>Student Search and Request Workflow</h2>
      </div>
      <div class="tabs">
        <el-button :type="activeTab === 'discover' ? 'primary' : 'default'" round @click="switchTab('discover')">
          Discover Topics
        </el-button>
        <el-button :type="activeTab === 'requests' ? 'primary' : 'default'" round @click="switchTab('requests')">
          My Requests
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="messageState"
      :title="messageState.title"
      :type="messageState.kind"
      :description="messageDescription"
      show-icon
      :closable="true"
      @close="clearMessage"
    />

    <form class="filters" @submit.prevent="applySearch">
      <el-input v-model="form.keyword" placeholder="Search title, description, keywords, tags, supervisor" clearable />
      <el-select v-model="form.topicArea" clearable placeholder="Topic area">
        <el-option v-for="item in searchResult.facets.topicAreas" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="form.department" clearable placeholder="Department">
        <el-option v-for="item in searchResult.facets.departments" :key="item" :label="item" :value="item" />
      </el-select>
      <el-input v-model="form.tags" placeholder="Tags, separated by commas" clearable />
      <el-select v-model="form.sortBy">
        <el-option v-for="item in searchResult.facets.supportedSortBy" :key="item" :label="sortLabel(item)" :value="item" />
      </el-select>
      <el-select v-model="form.sortDirection">
        <el-option label="Descending" value="desc" />
        <el-option label="Ascending" value="asc" />
      </el-select>
      <el-select v-model="form.pageSize">
        <el-option label="5 per page" value="5" />
        <el-option label="10 per page" value="10" />
        <el-option label="20 per page" value="20" />
        <el-option label="50 per page" value="50" />
      </el-select>
      <el-button native-type="submit" type="primary">Search</el-button>
    </form>

    <div class="chips">
      <el-tag
        v-for="chip in activeChips"
        :key="chip.id"
        closable
        round
        @close="chip.remove"
      >
        {{ chip.label }}
      </el-tag>
      <span v-if="!activeChips.length" class="muted">No active filters</span>
    </div>

    <div v-if="activeTab === 'discover'" class="grid">
      <el-card shadow="never">
        <template #header>
          <div class="row">
            <div>
              <p class="eyebrow">Discovery</p>
              <strong>{{ resultSummary }}</strong>
            </div>
            <div class="row">
              <el-button :disabled="!searchResult.hasPrevious" @click="changePage(-1)">Previous</el-button>
              <span class="muted">Page {{ Number(state.page) + 1 }} / {{ Math.max(searchResult.totalPages, 1) }}</span>
              <el-button :disabled="!searchResult.hasNext" @click="changePage(1)">Next</el-button>
            </div>
          </div>
        </template>

        <el-skeleton v-if="loadingResults" :rows="6" animated />
        <el-empty v-else-if="!searchResult.items.length" description="No matching topics." />
        <div v-else class="stack">
          <article v-for="item in searchResult.items" :key="item.id" class="item">
            <div class="row item-head">
              <div>
                <p class="eyebrow">Available Topic</p>
                <h3>{{ item.title }}</h3>
              </div>
              <el-tag :type="badgeType(item.statusBadgeTone)" round>{{ item.status }}</el-tag>
            </div>
            <p class="copy">{{ item.statusMessage }}</p>
            <div class="meta">
              <span>Topic: {{ item.topicArea }}</span>
              <span>Dept: {{ item.department }}</span>
              <span>Cycle: {{ item.cycleCode }}</span>
              <span>Supervisor: {{ item.supervisorName || 'TBC' }}</span>
            </div>
            <div class="chips">
              <el-tag v-for="tag in item.tags" :key="`${item.id}-${tag}`" size="small" round>{{ tag }}</el-tag>
            </div>
            <div class="row">
              <div class="chips">
                <el-tag v-for="action in item.allowedStudentActions" :key="`${item.id}-${action}`" size="small" effect="plain" round>
                  {{ formatAction(action) }}
                </el-tag>
              </div>
              <el-button plain type="primary" @click="openProject(item.id)">
                {{ state.projectId === item.id ? 'Viewing Detail' : 'Inspect Topic' }}
              </el-button>
            </div>
          </article>
        </div>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="row">
            <div>
              <p class="eyebrow">Detail</p>
              <strong>{{ detail ? detail.title : 'Select a topic to inspect' }}</strong>
            </div>
            <el-button v-if="detail" plain @click="closeProject">Return</el-button>
          </div>
        </template>

        <el-skeleton v-if="loadingDetail" :rows="8" animated />
        <div v-else-if="detail" class="stack">
          <div class="row">
            <div class="chips">
              <el-tag :type="badgeType(detail.statusBadgeTone)" round>{{ detail.status }}</el-tag>
              <el-tag round effect="plain">{{ detail.cycleCode }}</el-tag>
              <el-tag round effect="plain">{{ detail.supervisorName || 'Supervisor TBC' }}</el-tag>
            </div>
          </div>
          <p class="copy">{{ detail.description }}</p>
          <div class="meta">
            <span>Topic: {{ detail.topicArea }}</span>
            <span>Dept: {{ detail.department }}</span>
            <span>Keywords: {{ detail.keywords || 'None' }}</span>
            <span>Rule: {{ detail.statusMessage }}</span>
          </div>
          <div class="chips">
            <el-tag v-for="tag in detail.tags" :key="`detail-${tag}`" size="small" round>{{ tag }}</el-tag>
          </div>

          <div class="stack">
            <p class="eyebrow">Request Submission</p>
            <el-input v-model="requestForm.selectedResumeRef" placeholder="resume://your-username/default" @input="saveDraft" />
            <el-input v-model="requestForm.selectedResumeLabel" placeholder="Default Resume" @input="saveDraft" />
            <el-input
              v-model="requestForm.motivation"
              type="textarea"
              :rows="4"
              placeholder="Explain why this topic is a strong fit for you."
              @input="saveDraft"
            />
            <el-input
              v-model="requestForm.note"
              type="textarea"
              :rows="3"
              placeholder="Optional supporting note."
              @input="saveDraft"
            />
            <div class="row">
              <el-tag :type="detail.canApply ? 'success' : 'info'" round>
                {{ detail.canApply ? 'Ready to Review' : 'Unavailable' }}
              </el-tag>
              <el-button :disabled="!detail.canApply" :loading="submittingRequest" type="primary" @click="reviewSubmission">
                Review Submission
              </el-button>
            </div>
          </div>
        </div>
        <el-empty v-else description="Search context is preserved in the URL while you move between results and detail." />
      </el-card>
    </div>

    <el-card v-else shadow="never">
      <template #header>
        <div class="row">
          <div>
            <p class="eyebrow">History</p>
            <strong>Request records remain visible after withdrawal.</strong>
          </div>
          <el-button plain :loading="loadingRequests" @click="loadRequests">Refresh</el-button>
        </div>
      </template>

      <el-skeleton v-if="loadingRequests" :rows="6" animated />
      <el-empty v-else-if="!requests.length" description="No requests have been submitted yet." />
      <div v-else class="stack">
        <article v-for="item in requests" :key="item.id" class="item">
          <div class="row item-head">
            <div>
              <p class="eyebrow">Request Record</p>
              <h3>{{ item.projectTitle }}</h3>
            </div>
            <el-tag :type="badgeType(item.statusBadgeTone)" round>{{ item.status }}</el-tag>
          </div>
          <p class="copy">{{ item.statusMessage }}</p>
          <div class="meta">
            <span>Cycle: {{ item.cycleCode }}</span>
            <span>Resume: {{ item.selectedResumeLabel }}</span>
            <span>Created: {{ formatDate(item.createdAt) }}</span>
            <span>Withdrawn: {{ item.withdrawnAt ? formatDate(item.withdrawnAt) : 'Not withdrawn' }}</span>
          </div>
          <div class="row">
            <div class="chips">
              <el-tag v-for="action in item.allowedStudentActions" :key="`${item.id}-${action}`" size="small" effect="plain" round>
                {{ formatAction(action) }}
              </el-tag>
            </div>
            <el-button v-if="item.canWithdraw" type="warning" plain @click="reviewWithdrawal(item)">Withdraw</el-button>
          </div>
        </article>
      </div>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px">
      <div class="stack">
        <template v-if="dialog.mode === 'submit'">
          <div><strong>Project:</strong> {{ detail?.title }}</div>
          <div><strong>Resume:</strong> {{ requestForm.selectedResumeRef }}</div>
          <div><strong>Label:</strong> {{ requestForm.selectedResumeLabel }}</div>
          <div><strong>Motivation:</strong> {{ requestForm.motivation }}</div>
          <div><strong>Note:</strong> {{ requestForm.note || 'No additional note supplied.' }}</div>
        </template>
        <template v-else>
          <div><strong>Project:</strong> {{ dialog.payload?.projectTitle }}</div>
          <div><strong>Status:</strong> {{ dialog.payload?.status }}</div>
          <div class="muted">This action keeps the record in history and changes its state to WITHDRAWN.</div>
        </template>
      </div>

      <template #footer>
        <el-button @click="closeDialog">Cancel</el-button>
        <el-button type="primary" :loading="dialog.loading" @click="confirmDialogAction">Confirm</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const defaults = {
  tab: 'discover',
  keyword: '',
  topicArea: '',
  department: '',
  tags: '',
  sortBy: 'updatedAt',
  sortDirection: 'desc',
  page: '0',
  pageSize: '10',
  projectId: ''
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const form = reactive({ keyword: '', topicArea: '', department: '', tags: '', sortBy: 'updatedAt', sortDirection: 'desc', pageSize: '10' })
const requestForm = reactive({ selectedResumeRef: '', selectedResumeLabel: 'Default Resume', motivation: '', note: '' })
const detail = ref(null)
const requests = ref([])
const loadingResults = ref(false)
const loadingDetail = ref(false)
const loadingRequests = ref(false)
const submittingRequest = ref(false)
const messageState = ref(null)
const dialog = reactive({ visible: false, title: '', mode: '', payload: null, loading: false })

const searchResult = reactive({
  items: [],
  facets: { topicAreas: [], departments: [], tags: [], supportedSortBy: ['updatedAt', 'createdAt', 'title', 'department', 'topicArea', 'cycleCode'] },
  totalItems: 0,
  totalPages: 0,
  hasNext: false,
  hasPrevious: false
})

const state = computed(() => ({
  tab: q(route.query.tab, defaults.tab),
  keyword: q(route.query.keyword, defaults.keyword),
  topicArea: q(route.query.topicArea, defaults.topicArea),
  department: q(route.query.department, defaults.department),
  tags: q(route.query.tags, defaults.tags),
  sortBy: q(route.query.sortBy, defaults.sortBy),
  sortDirection: q(route.query.sortDirection || route.query.sortDir, defaults.sortDirection),
  page: q(route.query.page, defaults.page),
  pageSize: q(route.query.pageSize || route.query.size, defaults.pageSize),
  projectId: q(route.query.projectId, defaults.projectId)
}))

const activeTab = computed(() => state.value.tab)
const resultSummary = computed(() => `${searchResult.totalItems} topic${searchResult.totalItems === 1 ? '' : 's'} across ${Math.max(searchResult.totalPages, 1)} page${searchResult.totalPages === 1 ? '' : 's'}.`)
const messageDescription = computed(() => {
  if (!messageState.value) return ''
  const parts = [messageState.value.message, ...messageState.value.details]
  if (messageState.value.nextAction) parts.push(`Next step: ${messageState.value.nextAction}`)
  return parts.join(' | ')
})
const activeChips = computed(() => {
  const chips = []
  if (state.value.keyword) chips.push({ id: 'keyword', label: `Keyword: ${state.value.keyword}`, remove: () => updateQuery({ keyword: '', page: '0', projectId: '' }) })
  if (state.value.topicArea) chips.push({ id: 'topicArea', label: `Topic: ${state.value.topicArea}`, remove: () => updateQuery({ topicArea: '', page: '0', projectId: '' }) })
  if (state.value.department) chips.push({ id: 'department', label: `Dept: ${state.value.department}`, remove: () => updateQuery({ department: '', page: '0', projectId: '' }) })
  splitTags(state.value.tags).forEach((tag) => chips.push({
    id: `tag-${tag}`,
    label: `Tag: ${tag}`,
    remove: () => updateQuery({ tags: splitTags(state.value.tags).filter((item) => item !== tag).join(', '), page: '0', projectId: '' })
  }))
  if (state.value.sortBy !== defaults.sortBy || state.value.sortDirection !== defaults.sortDirection) {
    chips.push({ id: 'sort', label: `Sort: ${state.value.sortBy}/${state.value.sortDirection}`, remove: () => updateQuery({ sortBy: defaults.sortBy, sortDirection: defaults.sortDirection, page: '0', projectId: '' }) })
  }
  return chips
})

watch(() => route.query, async () => {
  syncForm()
  await loadSearchResults()
  if (state.value.projectId) await loadDetail(state.value.projectId)
  else detail.value = null
  if (activeTab.value === 'requests') await loadRequests()
}, { immediate: true, deep: true })

function q(value, fallback) {
  if (Array.isArray(value)) return value[0] ?? fallback
  return value ?? fallback
}

function syncForm() {
  form.keyword = state.value.keyword
  form.topicArea = state.value.topicArea
  form.department = state.value.department
  form.tags = state.value.tags
  form.sortBy = state.value.sortBy
  form.sortDirection = state.value.sortDirection
  form.pageSize = state.value.pageSize
}

function cleanedQuery(patch) {
  const merged = { ...state.value, ...patch }
  const next = {}
  Object.entries(merged).forEach(([key, value]) => {
    const normalized = String(value ?? '').trim()
    if (!normalized) return
    if (key === 'tab' && normalized === defaults.tab) return
    if (key === 'page' && normalized === defaults.page) return
    if (key === 'pageSize' && normalized === defaults.pageSize) return
    if (!['page', 'pageSize'].includes(key) && defaults[key] !== undefined && normalized === defaults[key]) return
    next[key] = normalized
  })
  return next
}

async function updateQuery(patch, replace = false) {
  const target = { path: '/student', query: cleanedQuery(patch) }
  if (replace) await router.replace(target)
  else await router.push(target)
}

async function switchTab(tab) {
  await updateQuery({ tab })
}

async function applySearch() {
  clearMessage()
  await updateQuery({ ...form, page: '0', projectId: '', tab: 'discover' })
}

async function changePage(delta) {
  await updateQuery({ page: String(Number(state.value.page) + delta), projectId: '' })
}

async function openProject(projectId) {
  await updateQuery({ projectId, tab: 'discover' })
}

async function closeProject() {
  await updateQuery({ projectId: '' })
}

async function loadSearchResults() {
  if (!userStore.token) return
  loadingResults.value = true
  try {
    const { data } = await axios.get('/api/module4/student/projects', {
      headers: authHeaders(),
      params: {
        keyword: state.value.keyword || undefined,
        topicArea: state.value.topicArea || undefined,
        department: state.value.department || undefined,
        tags: state.value.tags || undefined,
        sortBy: state.value.sortBy,
        sortDirection: state.value.sortDirection,
        page: state.value.page,
        pageSize: state.value.pageSize
      }
    })
    searchResult.items = data.items || []
    searchResult.facets = {
      topicAreas: data.facets?.topicAreas || [],
      departments: data.facets?.departments || [],
      tags: data.facets?.tags || [],
      supportedSortBy: data.facets?.supportedSortBy || searchResult.facets.supportedSortBy
    }
    searchResult.totalItems = data.totalItems || 0
    searchResult.totalPages = data.totalPages || 0
    searchResult.hasNext = Boolean(data.hasNext)
    searchResult.hasPrevious = Boolean(data.hasPrevious)
  } catch (error) {
    searchResult.items = []
    searchResult.totalItems = 0
    searchResult.totalPages = 0
    searchResult.hasNext = false
    searchResult.hasPrevious = false
    showApiError(error, 'Search failed.')
  } finally {
    loadingResults.value = false
  }
}

async function loadDetail(projectId) {
  if (!userStore.token) return
  loadingDetail.value = true
  try {
    const { data } = await axios.get(`/api/module4/student/projects/${projectId}`, { headers: authHeaders() })
    detail.value = data
    loadDraft(projectId)
  } catch (error) {
    detail.value = null
    showApiError(error, 'Unable to load project detail.')
  } finally {
    loadingDetail.value = false
  }
}

async function loadRequests() {
  if (!userStore.token) return
  loadingRequests.value = true
  try {
    const { data } = await axios.get('/api/module4/student/requests/me', { headers: authHeaders() })
    requests.value = data || []
  } catch (error) {
    requests.value = []
    showApiError(error, 'Unable to load request history.')
  } finally {
    loadingRequests.value = false
  }
}

function authHeaders() {
  return { Authorization: `Bearer ${userStore.token}` }
}

function reviewSubmission() {
  const issues = []
  if (!detail.value?.canApply) issues.push('This project is not available for submission.')
  if (!requestForm.selectedResumeRef.trim()) issues.push('Resume reference is required.')
  if (requestForm.selectedResumeLabel.trim().length < 3) issues.push('Resume label must be at least 3 characters long.')
  if (requestForm.motivation.trim().length < 20) issues.push('Motivation must be at least 20 characters long.')
  if (issues.length) {
    setMessage('error', 'Review Blocked', 'The request form is incomplete.', issues, 'Complete the fields and review again.')
    return
  }
  dialog.visible = true
  dialog.title = 'Confirm Submission'
  dialog.mode = 'submit'
  dialog.payload = null
}

function reviewWithdrawal(item) {
  dialog.visible = true
  dialog.title = 'Confirm Withdrawal'
  dialog.mode = 'withdraw'
  dialog.payload = item
}

function closeDialog() {
  dialog.visible = false
  dialog.mode = ''
  dialog.payload = null
  dialog.loading = false
}

async function confirmDialogAction() {
  if (dialog.mode === 'submit') await submitRequest()
  else await withdrawRequest()
}

async function submitRequest() {
  if (!detail.value) return
  dialog.loading = true
  submittingRequest.value = true
  try {
    await axios.post('/api/module4/student/requests', {
      projectId: detail.value.id,
      selectedResumeRef: requestForm.selectedResumeRef.trim(),
      selectedResumeLabel: requestForm.selectedResumeLabel.trim(),
      motivation: requestForm.motivation.trim(),
      note: requestForm.note.trim()
    }, { headers: authHeaders() })
    sessionStorage.removeItem(draftKey(detail.value.id))
    closeDialog()
    clearMessage()
    ElMessage.success('Request submitted successfully.')
    await updateQuery({ tab: 'requests', projectId: '' })
  } catch (error) {
    dialog.loading = false
    showApiError(error, 'Request submission failed.')
  } finally {
    submittingRequest.value = false
  }
}

async function withdrawRequest() {
  dialog.loading = true
  try {
    await axios.patch(`/api/module4/student/requests/${dialog.payload.id}/withdraw`, null, { headers: authHeaders() })
    closeDialog()
    clearMessage()
    ElMessage.success('Request withdrawn successfully.')
    await loadRequests()
  } catch (error) {
    dialog.loading = false
    showApiError(error, 'Withdrawal failed.')
  }
}

function draftKey(projectId) {
  return `module4-request-draft-${projectId}`
}

function loadDraft(projectId) {
  const raw = sessionStorage.getItem(draftKey(projectId))
  if (raw) {
    try {
      const parsed = JSON.parse(raw)
      requestForm.selectedResumeRef = parsed.selectedResumeRef || ''
      requestForm.selectedResumeLabel = parsed.selectedResumeLabel || 'Default Resume'
      requestForm.motivation = parsed.motivation || ''
      requestForm.note = parsed.note || ''
      return
    } catch {
      sessionStorage.removeItem(draftKey(projectId))
    }
  }
  requestForm.selectedResumeRef = `resume://${userStore.username || 'student'}/default`
  requestForm.selectedResumeLabel = 'Default Resume'
  requestForm.motivation = ''
  requestForm.note = ''
}

function saveDraft() {
  if (!detail.value?.id) return
  sessionStorage.setItem(draftKey(detail.value.id), JSON.stringify({ ...requestForm }))
}

function splitTags(value) {
  return String(value || '').split(',').map((item) => item.trim()).filter(Boolean)
}

function badgeType(tone) {
  return { positive: 'success', warning: 'warning', danger: 'danger', info: 'info', muted: 'info' }[tone] || 'info'
}

function formatAction(action) {
  return action.replaceAll('_', ' ')
}

function sortLabel(value) {
  return {
    updatedAt: 'Latest Activity',
    createdAt: 'Recently Created',
    title: 'Title',
    department: 'Department',
    topicArea: 'Topic Area',
    cycleCode: 'Cycle'
  }[value] || value
}

function formatDate(value) {
  return new Date(value).toLocaleString()
}

function setMessage(kind, title, message, details = [], nextAction = '') {
  messageState.value = { kind, title, message, details, nextAction }
}

function clearMessage() {
  messageState.value = null
}

function showApiError(error, fallback) {
  const payload = error.response?.data || {}
  setMessage(
    'error',
    payload.code ? String(payload.code).replaceAll('_', ' ') : 'Request Failed',
    payload.message || fallback,
    Array.isArray(payload.details) ? payload.details : [],
    payload.nextAction || 'Review the current state and try again.'
  )
}
</script>

<style scoped>
.module4{display:flex;flex-direction:column;gap:16px;padding:24px}.head,.row{display:flex;align-items:center;justify-content:space-between;gap:12px}.grid{display:grid;grid-template-columns:1.15fr .95fr;gap:16px}.filters{display:grid;grid-template-columns:2fr 1fr 1fr 1.3fr 1fr 1fr 1fr auto;gap:10px}.stack{display:flex;flex-direction:column;gap:14px}.item{padding:16px;border:1px solid rgba(148,163,184,.16);border-radius:20px;background:linear-gradient(135deg,rgba(255,255,255,.96),rgba(239,246,255,.86))}.item-head{align-items:flex-start}.eyebrow{margin:0;font-size:.78rem;letter-spacing:.12em;text-transform:uppercase;color:#0f766e}.copy,.muted{color:#64748b}.meta{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;color:#334155}.chips{display:flex;flex-wrap:wrap;gap:8px}.tabs{display:flex;gap:10px;flex-wrap:wrap}h2,h3{margin:0;color:#0f172a}@media (max-width:1100px){.grid,.filters,.meta{grid-template-columns:1fr}}@media (max-width:760px){.module4,.head,.row{padding:18px;flex-direction:column;align-items:stretch}}
</style>
