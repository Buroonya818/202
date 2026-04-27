import { ref } from 'vue'
import api from '@/lib/api'

const studentNotifications = ref([])
const teacherNotifications = ref([])
const studentUnread = ref(false)
const teacherUnread = ref(false)

function getSeenKey(role) {
  return `flow-notifications-last-seen-${role}`
}

function hasUnread(items, role) {
  const seenValue = localStorage.getItem(getSeenKey(role))
  const seenTime = seenValue ? new Date(seenValue).getTime() : 0
  return (items || []).some((item) => {
    if (item?.sourceType === 'EMERGENCY_NOTICE') {
      return !item.acknowledged
    }
    const createdAt = item?.createdAt ? new Date(String(item.createdAt).replace(' ', 'T')).getTime() : 0
    return createdAt > seenTime
  })
}

function markSeen(role) {
  localStorage.setItem(getSeenKey(role), new Date().toISOString())
  if (role === 'student') {
    studentUnread.value = hasUnread(studentNotifications.value, 'student')
    return
  }
  teacherUnread.value = hasUnread(teacherNotifications.value, 'teacher')
}

export function useFlowNotifications() {
  function markNoticeAcknowledged(noticeId) {
    studentNotifications.value = markNoticeAcknowledgedInItems(studentNotifications.value, noticeId)
    teacherNotifications.value = markNoticeAcknowledgedInItems(teacherNotifications.value, noticeId)
    studentUnread.value = hasUnread(studentNotifications.value, 'student')
    teacherUnread.value = hasUnread(teacherNotifications.value, 'teacher')
  }

  function toCombinedItems(flowItems, notices) {
    const noticeItems = (notices || []).map((notice) => ({
      id: `notice-${notice.noticeId}`,
      sourceType: 'EMERGENCY_NOTICE',
      category: 'EMERGENCY_NOTICE',
      title: notice.title,
      message: notice.content,
      severity: notice.severity,
      active: !!notice.active,
      acknowledged: !!notice.acknowledged,
      noticeId: notice.noticeId,
      createdAt: notice.publishedAt
    }))
    const flowNotificationItems = (flowItems || []).map((item) => ({
      ...item,
      sourceType: 'FLOW'
    }))
    const activeNotices = noticeItems.filter((item) => item.active)
    const historicalNotices = noticeItems.filter((item) => !item.active)
    activeNotices.sort(compareByCreatedAtDesc)
    historicalNotices.sort(compareByCreatedAtDesc)
    flowNotificationItems.sort(compareByCreatedAtDesc)
    return [...activeNotices, ...historicalNotices, ...flowNotificationItems]
  }

  async function fetchStudentNotifications() {
    const [flowResponse, noticeResponse] = await Promise.all([
      api.get('/flow/student/notifications'),
      api.get('/notices/recent')
    ])
    studentNotifications.value = toCombinedItems(
      flowResponse.data?.data?.items || [],
      noticeResponse.data?.data || []
    )
    studentUnread.value = hasUnread(studentNotifications.value, 'student')
    return studentNotifications.value
  }

  async function fetchTeacherNotifications() {
    const [flowResponse, noticeResponse] = await Promise.all([
      api.get('/flow/teacher/notifications'),
      api.get('/notices/recent')
    ])
    teacherNotifications.value = toCombinedItems(
      flowResponse.data?.data?.items || [],
      noticeResponse.data?.data || []
    )
    teacherUnread.value = hasUnread(teacherNotifications.value, 'teacher')
    return teacherNotifications.value
  }

  return {
    studentNotifications,
    teacherNotifications,
    studentUnread,
    teacherUnread,
    fetchStudentNotifications,
    fetchTeacherNotifications,
    markSeen,
    markNoticeAcknowledged
  }
}

function compareByCreatedAtDesc(left, right) {
  const leftTime = left?.createdAt ? new Date(String(left.createdAt).replace(' ', 'T')).getTime() : 0
  const rightTime = right?.createdAt ? new Date(String(right.createdAt).replace(' ', 'T')).getTime() : 0
  return rightTime - leftTime
}

function markNoticeAcknowledgedInItems(items, noticeId) {
  const acknowledgedNotice = (items || []).find((item) => item?.sourceType === 'EMERGENCY_NOTICE' && item.noticeId === noticeId)
  if (!acknowledgedNotice?.createdAt) {
    return items || []
  }
  const acknowledgedTime = new Date(String(acknowledgedNotice.createdAt).replace(' ', 'T')).getTime()
  return (items || []).map((item) => {
    if (item?.sourceType !== 'EMERGENCY_NOTICE') {
      return item
    }
    const itemTime = item?.createdAt ? new Date(String(item.createdAt).replace(' ', 'T')).getTime() : 0
    return {
      ...item,
      acknowledged: item.acknowledged || itemTime <= acknowledgedTime
    }
  })
}
