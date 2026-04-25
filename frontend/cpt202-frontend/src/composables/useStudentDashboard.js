import { ref } from 'vue'
import api from '@/lib/api'

export function useStudentDashboard() {
  const dashboard = ref({})

  async function fetchDashboard(params = {}) {
    const response = await api.get('/flow/student/dashboard', { params })
    dashboard.value = response.data?.data || {}
    return dashboard.value
  }

  function text(value) {
    if (typeof value !== 'string') return value || ''
    return value.replace(/\\u([0-9a-fA-F]{4})/g, (_, hex) => String.fromCharCode(parseInt(hex, 16)))
  }

  function displayList(values) {
    return (values || []).map((item) => text(item)).filter(Boolean)
  }

  function teacherLine(teacher = {}) {
    return [text(teacher.name), text(teacher.department)].filter(Boolean).join(' · ')
  }

  function formatDateTime(value) {
    const parsed = parseDateValue(value)
    if (!parsed) return '-'

    const year = parsed.getFullYear()
    const month = String(parsed.getMonth() + 1).padStart(2, '0')
    const day = String(parsed.getDate()).padStart(2, '0')
    const hours = String(parsed.getHours()).padStart(2, '0')
    const minutes = String(parsed.getMinutes()).padStart(2, '0')
    return `${day} ${month} ${year} ${hours}:${minutes}`
  }

  function formatDate(value) {
    const parsed = parseDateValue(value)
    if (!parsed) return '-'
    const year = parsed.getFullYear()
    const month = String(parsed.getMonth() + 1).padStart(2, '0')
    const day = String(parsed.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
  }

  function parseDateValue(value) {
    if (!value) return null
    if (value instanceof Date) return value
    const parsed = new Date(String(value).replace(' ', 'T'))
    return Number.isNaN(parsed.getTime()) ? null : parsed
  }

  function statusText(status) {
    const map = {
      PENDING: '审核中',
      PROVISIONAL_ACCEPTED: '待确认录取',
      ACCEPTED: '已接受',
      REJECTED: '已拒绝',
      WITHDRAWN: '已撤回'
    }
    return map[status] || status || '未知状态'
  }

  function statusClass(status) {
    if (status === 'PENDING') return 'submitted'
    if (status === 'PROVISIONAL_ACCEPTED') return 'interview'
    if (status === 'ACCEPTED') return 'waiting'
    if (status === 'REJECTED') return 'danger'
    return 'submitted'
  }

  function roleText(role) {
    return role === 'GROUP_LEADER' ? 'Group Leader' : 'Member'
  }

  function canWithdraw(application) {
    return application?.status === 'PENDING' && !application?.interviewSlots?.length
  }

  function canRespondInterview(application) {
    return application?.status === 'PENDING' && application?.interviewSlots?.length && application?.interviewAccepted == null
  }

  function completionPercent(student = dashboard.value.student || {}) {
    const requiredFields = [
      student.name,
      student.studentNo,
      student.department,
      student.major,
      student.grade
    ]
    const completeCount = requiredFields.filter((item) => typeof item === 'string' ? item.trim() : !!item).length
    return Math.round((completeCount / 5) * 100)
  }

  function isProfileReady(student = dashboard.value.student || {}) {
    return completionPercent(student) === 100
  }

  return {
    dashboard,
    fetchDashboard,
    text,
    displayList,
    teacherLine,
    formatDateTime,
    formatDate,
    parseDateValue,
    statusText,
    statusClass,
    roleText,
    canWithdraw,
    canRespondInterview,
    completionPercent,
    isProfileReady
  }
}
