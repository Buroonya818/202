<template>
  <section class="outcome-panel" :class="{ editable, compact }">
    <div class="outcome-head">
      <div class="outcome-title">
        <span class="eyebrow">{{ eyebrow }}</span>
        <h3>{{ title }}</h3>
        <p>{{ description }}</p>
      </div>

      <div class="outcome-actions">
        <span class="publish-pill" :class="publicationClass">{{ publicationText }}</span>
        <a
          v-if="hasPoster"
          class="icon-link"
          :href="posterUrl"
          target="_blank"
          rel="noreferrer"
        >
          <el-icon><View /></el-icon>
          Open
        </a>
        <label
          v-if="editable"
          class="icon-link upload-link"
          :class="{ disabled: uploadDisabled || uploadingPoster }"
        >
          <el-icon><UploadFilled /></el-icon>
          {{ uploadingPoster ? 'Uploading' : 'Upload Poster' }}
          <input
            type="file"
            hidden
            :disabled="uploadDisabled || uploadingPoster"
            accept=".pdf,.png,.jpg,.jpeg,.webp"
            @change="handlePosterChange"
          />
        </label>
      </div>
    </div>

    <div class="outcome-body">
      <div class="poster-stage">
        <div v-if="hasPoster" class="poster-meta">
          <div>
            <strong>{{ posterDisplayName }}</strong>
            <span v-if="posterMeta">{{ posterMeta }}</span>
          </div>
        </div>

        <template v-if="hasPoster">
          <img
            v-if="posterPreviewKind === 'image'"
            :src="posterUrl"
            :alt="posterDisplayName"
            class="poster-image"
          />

          <iframe
            v-else-if="posterPreviewKind === 'pdf'"
            :src="posterPreviewUrl"
            title="Project outcome poster"
            class="poster-frame"
          ></iframe>

          <div v-else class="poster-unavailable">
            <div class="empty-icon">
              <el-icon><Document /></el-icon>
            </div>
            <h4>Preview unavailable</h4>
            <p>This poster file type cannot be previewed inline. Use Open to view it in a new tab.</p>
          </div>
        </template>

        <div v-else class="poster-empty">
          <div class="empty-icon">
            <el-icon><Document /></el-icon>
          </div>
          <h4>{{ posterEmptyTitle }}</h4>
          <p>{{ posterEmptyText }}</p>
        </div>
      </div>

      <aside class="summary-panel">
        <div class="summary-head">
          <span class="eyebrow">Project Summary</span>
          <strong>{{ summaryCount }}/300</strong>
        </div>

        <template v-if="editable">
          <el-input
            v-model="summaryDraft"
            class="summary-input"
            type="textarea"
            :rows="8"
            maxlength="300"
            show-word-limit
            :placeholder="summaryPlaceholder"
          />
          <button
            type="button"
            class="save-btn"
            :disabled="!canSaveSummary"
            @click="saveSummary"
          >
            <el-icon><Check /></el-icon>
            {{ savingSummary ? 'Saving' : 'Save Summary' }}
          </button>
        </template>

        <template v-else>
          <p v-if="cleanSummary" class="summary-text">{{ cleanSummary }}</p>
          <p v-else class="summary-empty">{{ summaryEmptyText }}</p>
        </template>

        <p v-if="summaryMeta" class="meta-line">{{ summaryMeta }}</p>
      </aside>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Check, Document, UploadFilled, View } from '@element-plus/icons-vue'

// Shared outcome surface: Workspace edits the single ProjectClosure poster/summary,
// while Project Detail renders the same data read-only after teacher publication.
const props = defineProps({
  eyebrow: { type: String, default: 'Project Outcome' },
  title: { type: String, default: 'Project Outcome' },
  description: { type: String, default: 'Poster and summary are shared by the whole project team.' },
  posterUrl: { type: String, default: '' },
  posterFilename: { type: String, default: '' },
  posterUpdatedBy: { type: String, default: '' },
  posterUpdatedAt: { type: String, default: '' },
  projectSummary: { type: String, default: '' },
  summaryUpdatedBy: { type: String, default: '' },
  summaryUpdatedAt: { type: String, default: '' },
  editable: { type: Boolean, default: false },
  compact: { type: Boolean, default: false },
  uploadDisabled: { type: Boolean, default: false },
  uploadingPoster: { type: Boolean, default: false },
  saveDisabled: { type: Boolean, default: false },
  savingSummary: { type: Boolean, default: false },
  published: { type: Boolean, default: false },
  publicationDecision: { type: Boolean, default: null },
  posterEmptyTitle: { type: String, default: 'No poster uploaded yet' },
  posterEmptyText: { type: String, default: 'Upload the shared final poster when it is ready.' },
  summaryEmptyText: { type: String, default: 'No project summary has been added yet.' },
  summaryPlaceholder: { type: String, default: 'Summarize the final outcome in 300 characters or fewer.' }
})

const emit = defineEmits(['upload-poster', 'save-summary'])

const summaryDraft = ref(props.projectSummary || '')

watch(
  () => props.projectSummary,
  (value) => {
    summaryDraft.value = value || ''
  }
)

const hasPoster = computed(() => !!props.posterUrl)
const cleanSummary = computed(() => String(props.projectSummary || '').trim())
const summaryCount = computed(() => summaryDraft.value.length)
const hasSummaryChanges = computed(() => summaryDraft.value !== (props.projectSummary || ''))
const canSaveSummary = computed(() => (
  props.editable
  && !props.saveDisabled
  && !props.savingSummary
  && summaryCount.value <= 300
  && hasSummaryChanges.value
))

const posterDisplayName = computed(() => {
  if (props.posterFilename) return props.posterFilename
  const parts = String(props.posterUrl || '').split('/')
  return parts[parts.length - 1] || 'Final poster'
})

const posterMeta = computed(() => buildMeta(props.posterUpdatedBy, props.posterUpdatedAt))
const summaryMeta = computed(() => buildMeta(props.summaryUpdatedBy, props.summaryUpdatedAt))
const posterPreviewKind = computed(() => {
  const extension = fileExtension(props.posterFilename) || fileExtension(props.posterUrl)
  if (['png', 'jpg', 'jpeg', 'webp'].includes(extension)) return 'image'
  if (extension === 'pdf') return 'pdf'
  return 'file'
})
const posterPreviewUrl = computed(() => {
  if (posterPreviewKind.value !== 'pdf' || !props.posterUrl) return props.posterUrl
  if (props.posterUrl.includes('#')) return props.posterUrl
  return `${props.posterUrl}#toolbar=0&navpanes=0&scrollbar=1&view=FitH`
})

const publicationText = computed(() => {
  if (props.published) return 'Published'
  if (props.publicationDecision === false) return 'Private'
  if (hasPoster.value) return 'Ready'
  return 'Pending'
})

const publicationClass = computed(() => ({
  published: props.published,
  private: props.publicationDecision === false,
  ready: hasPoster.value && !props.published && props.publicationDecision !== false
}))

function buildMeta(actor, timestamp) {
  const parts = []
  if (actor) parts.push(`Updated by ${actor}`)
  if (timestamp) parts.push(formatDateTime(timestamp))
  return parts.join(' / ')
}

function formatDateTime(value) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function fileExtension(value) {
  const cleanPath = String(value || '').split(/[?#]/)[0].trim().toLowerCase()
  const filename = cleanPath.substring(cleanPath.lastIndexOf('/') + 1)
  const dotIndex = filename.lastIndexOf('.')
  return dotIndex === -1 ? '' : filename.substring(dotIndex + 1)
}

function handlePosterChange(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (file) {
    emit('upload-poster', file)
  }
}

function saveSummary() {
  if (!canSaveSummary.value) return
  emit('save-summary', summaryDraft.value.trim())
}
</script>

<style scoped>
.outcome-panel {
  --outcome-surface: #ffffff;
  --outcome-soft: #fafafe;
  --outcome-border: #e8eaf3;
  --outcome-heading: #23306b;
  --outcome-text: #27304f;
  --outcome-muted: #777d98;
  --outcome-coral: #ff6767;
  --outcome-coral-soft: #fff1f1;
  --outcome-blue: #4a78ff;
  --outcome-blue-soft: #eef4ff;
  --outcome-sage: #4f8a62;
  --outcome-sage-soft: #edf6ef;
  display: grid;
  gap: 18px;
  color: var(--outcome-text);
}

.outcome-head,
.outcome-actions,
.poster-meta,
.summary-head {
  display: flex;
  gap: 12px;
}

.outcome-head {
  align-items: flex-start;
  justify-content: space-between;
}

.outcome-title {
  display: grid;
  gap: 7px;
  min-width: 0;
}

.eyebrow {
  color: var(--outcome-coral);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0;
  text-transform: uppercase;
}

.outcome-title h3 {
  margin: 0;
  color: var(--outcome-heading);
  font-size: 24px;
  line-height: 1.18;
}

.outcome-title p,
.poster-empty p,
.summary-empty,
.meta-line {
  margin: 0;
  color: var(--outcome-muted);
  line-height: 1.65;
}

.outcome-actions {
  flex-wrap: wrap;
  justify-content: flex-end;
  align-items: center;
}

.publish-pill,
.icon-link,
.save-btn {
  border-radius: 12px;
  font: inherit;
  font-weight: 800;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
}

.publish-pill {
  padding: 8px 12px;
  color: #8c6b14;
  background: #fff7dd;
  font-size: 12px;
}

.publish-pill.published {
  color: var(--outcome-sage);
  background: var(--outcome-sage-soft);
}

.publish-pill.private {
  color: #68708f;
  background: #f4f5fa;
}

.publish-pill.ready {
  color: var(--outcome-blue);
  background: var(--outcome-blue-soft);
}

.icon-link,
.save-btn {
  border: 1px solid #ffd4d4;
  padding: 9px 14px;
  background: var(--outcome-coral-soft);
  color: var(--outcome-coral);
  cursor: pointer;
  text-decoration: none;
  transition: transform 0.18s ease, border-color 0.18s ease, background 0.18s ease;
}

.icon-link:hover,
.save-btn:hover {
  transform: translateY(-1px);
}

.icon-link.disabled,
.save-btn:disabled {
  opacity: 0.52;
  cursor: not-allowed;
  transform: none;
}

.outcome-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 18px;
  align-items: stretch;
}

.poster-stage,
.summary-panel {
  border: 1px solid var(--outcome-border);
  border-radius: 18px;
  background: var(--outcome-surface);
}

.poster-stage {
  overflow: hidden;
  min-height: 540px;
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
}

.poster-meta {
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid var(--outcome-border);
  background: var(--outcome-soft);
}

.poster-meta div {
  min-width: 0;
  display: grid;
  gap: 3px;
}

.poster-meta strong {
  color: var(--outcome-heading);
  overflow-wrap: anywhere;
}

.poster-meta span {
  color: var(--outcome-muted);
  font-size: 12px;
}

.poster-frame,
.poster-image,
.poster-unavailable {
  width: 100%;
  min-height: 720px;
  background: #ffffff;
}

.poster-frame {
  border: none;
}

.poster-image {
  height: 720px;
  display: block;
  padding: 16px;
  object-fit: contain;
  box-sizing: border-box;
}

.poster-unavailable {
  display: grid;
  align-content: center;
  justify-items: center;
  gap: 12px;
  padding: 34px;
  text-align: center;
}

.poster-unavailable h4 {
  margin: 0;
  color: var(--outcome-heading);
  font-size: 21px;
}

.poster-unavailable p {
  max-width: 420px;
}

.poster-empty {
  min-height: 540px;
  display: grid;
  align-content: center;
  justify-items: center;
  gap: 12px;
  padding: 34px;
  text-align: center;
  background:
    linear-gradient(135deg, #fffafa 0%, #f8fbff 100%),
    repeating-linear-gradient(90deg, rgba(255, 103, 103, 0.06) 0 1px, transparent 1px 28px);
}

.empty-icon {
  width: 62px;
  height: 62px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: var(--outcome-coral);
  background: #ffffff;
  box-shadow: 0 10px 22px rgba(36, 49, 104, 0.08);
}

.empty-icon .el-icon {
  font-size: 28px;
}

.poster-empty h4 {
  margin: 0;
  color: var(--outcome-heading);
  font-size: 21px;
}

.summary-panel {
  display: grid;
  align-content: start;
  gap: 14px;
  padding: 18px;
  background:
    linear-gradient(180deg, #ffffff 0%, #fbfcff 100%);
}

.summary-head {
  align-items: center;
  justify-content: space-between;
}

.summary-head strong {
  color: var(--outcome-muted);
  font-size: 12px;
}

.summary-input :deep(.el-textarea__inner) {
  border-radius: 14px;
  border-color: #dfe4ef;
  color: var(--outcome-text);
  line-height: 1.7;
  resize: vertical;
}

.save-btn {
  width: fit-content;
  background: var(--outcome-coral);
  color: #ffffff;
  border-color: var(--outcome-coral);
  box-shadow: 0 10px 22px rgba(255, 103, 103, 0.18);
}

.summary-text {
  margin: 0;
  color: var(--outcome-text);
  line-height: 1.8;
  white-space: pre-wrap;
}

.meta-line {
  font-size: 12px;
}

.compact .poster-stage,
.compact .poster-empty {
  min-height: 430px;
}

.compact .poster-frame,
.compact .poster-image,
.compact .poster-unavailable {
  min-height: 560px;
  height: 560px;
}

@media (max-width: 980px) {
  .outcome-head,
  .outcome-body {
    grid-template-columns: 1fr;
  }

  .outcome-head {
    display: grid;
  }

  .outcome-actions {
    justify-content: flex-start;
  }
}

@media (max-width: 640px) {
  .poster-stage,
  .poster-empty {
    min-height: 360px;
  }

  .poster-frame,
  .poster-image,
  .poster-unavailable,
  .compact .poster-frame {
    min-height: 460px;
    height: 460px;
  }

  .poster-meta {
    display: grid;
  }
}
</style>
