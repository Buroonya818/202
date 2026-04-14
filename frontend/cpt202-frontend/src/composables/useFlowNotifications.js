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
    const createdAt = item?.createdAt ? new Date(String(item.createdAt).replace(' ', 'T')).getTime() : 0
    return createdAt > seenTime
  })
}

function markSeen(role) {
  localStorage.setItem(getSeenKey(role), new Date().toISOString())
  if (role === 'student') {
    studentUnread.value = false
    return
  }
  teacherUnread.value = false
}

export function useFlowNotifications() {
  async function fetchStudentNotifications() {
    const response = await api.get('/flow/student/notifications')
    studentNotifications.value = response.data?.data?.items || []
    studentUnread.value = hasUnread(studentNotifications.value, 'student')
    return studentNotifications.value
  }

  async function fetchTeacherNotifications() {
    const response = await api.get('/flow/teacher/notifications')
    teacherNotifications.value = response.data?.data?.items || []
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
    markSeen
  }
}
