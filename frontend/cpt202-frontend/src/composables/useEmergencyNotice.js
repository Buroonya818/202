import { ref } from 'vue'
import api from '@/lib/api'

const activeNotice = ref(null)
const recentNotices = ref([])

export function useEmergencyNotice() {
  async function fetchActiveNotice() {
    const response = await api.get('/notices/active')
    activeNotice.value = response.data?.data || null
    return activeNotice.value
  }

  async function acknowledgeNotice(noticeId) {
    const response = await api.post('/notices/acknowledge', { noticeId })
    if (activeNotice.value?.noticeId === noticeId) {
      activeNotice.value = {
        ...activeNotice.value,
        acknowledged: true
      }
    }
    const acknowledgedNotice = recentNotices.value.find((notice) => notice.noticeId === noticeId)
    recentNotices.value = recentNotices.value.map((notice) => ({
      ...notice,
      acknowledged: notice.acknowledged || (
        acknowledgedNotice?.publishedAt &&
        notice?.publishedAt &&
        new Date(String(notice.publishedAt).replace(' ', 'T')).getTime() <=
          new Date(String(acknowledgedNotice.publishedAt).replace(' ', 'T')).getTime()
      )
    }))
    return response
  }

  async function fetchRecentNotices() {
    const response = await api.get('/notices/recent')
    recentNotices.value = response.data?.data || []
    return recentNotices.value
  }

  return {
    activeNotice,
    recentNotices,
    fetchActiveNotice,
    acknowledgeNotice,
    fetchRecentNotices
  }
}
