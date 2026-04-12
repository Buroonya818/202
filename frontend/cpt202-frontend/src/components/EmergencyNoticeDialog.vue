<template>
  <el-dialog
    v-model="visible"
    width="560px"
    :show-close="false"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    class="notice-dialog"
  >
    <template #header>
      <div class="notice-header">
        <span class="notice-pill" :class="severityClass">{{ notice?.severity || 'INFO' }}</span>
        <h3>{{ notice?.title || 'Emergency notice' }}</h3>
      </div>
    </template>

    <div v-if="notice" class="notice-body">
      <p>{{ notice.content }}</p>
      <small>Published {{ formatDate(notice.publishedAt) }}</small>
    </div>

    <template #footer>
      <el-button type="danger" @click="acknowledge">I have read this notice</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useEmergencyNotice } from '@/composables/useEmergencyNotice'

const props = defineProps({
  notice: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['acknowledged'])
const { acknowledgeNotice } = useEmergencyNotice()

const visible = computed({
  get: () => !!props.notice && !props.notice.acknowledged,
  set: () => {}
})

const severityClass = computed(() => String(props.notice?.severity || 'INFO').toLowerCase())

async function acknowledge() {
  if (!props.notice?.noticeId) return
  try {
    await acknowledgeNotice(props.notice.noticeId)
    ElMessage.success('Emergency notice acknowledged.')
    emit('acknowledged', props.notice.noticeId)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || 'Failed to acknowledge notice.')
  }
}

function formatDate(value) {
  if (!value) return '-'
  return new Date(String(value).replace(' ', 'T')).toLocaleString()
}
</script>

<style scoped>
.notice-header { display: grid; gap: 10px; }
.notice-pill {
  width: fit-content;
  padding: 6px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.08em;
}
.notice-pill.info { background: #e8f2ff; color: #2c6acb; }
.notice-pill.warning { background: #fff4e7; color: #b56a1f; }
.notice-pill.critical { background: #ffe8e3; color: #c13c2b; }
.notice-body { display: grid; gap: 14px; line-height: 1.75; color: #334; }
.notice-body p { margin: 0; white-space: pre-wrap; }
</style>
