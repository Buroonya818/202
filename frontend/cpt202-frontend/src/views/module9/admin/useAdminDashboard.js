import { ref } from 'vue'
import api from '@/lib/api'

const dashboard = ref({})
const operationLogs = ref([])
const specialRequests = ref([])
const qaProjects = ref([])
const projectQuestions = ref([])

export function useAdminDashboard() {
  async function fetchDashboard() {
    const response = await api.get('/admin/dashboard')
    dashboard.value = response.data?.data || {}
    return dashboard.value
  }

  async function deleteAccount(accountId) {
    return api.delete(`/admin/accounts/${accountId}`)
  }

  async function initializeSecondRound() {
    return api.post('/admin/second-round/initialize')
  }

  async function toggleBlindRecruiting(enabled) {
    return api.post('/admin/blind-recruiting', { enabled })
  }

  async function updateRecommendationPolicy(policy) {
    return api.post('/admin/recommendation-policy', { policy })
  }

  async function moderateQaPost(postId, payload) {
    return api.post(`/admin/qa/posts/${postId}/moderate`, payload)
  }

  async function fetchQaProjects() {
    const response = await api.get('/admin/projects/qa')
    qaProjects.value = response.data?.data || []
    return qaProjects.value
  }

  async function fetchProjectQuestions(projectCode) {
    if (!projectCode) {
      projectQuestions.value = []
      return projectQuestions.value
    }
    const response = await api.get(`/admin/projects/${encodeURIComponent(projectCode)}/questions`)
    projectQuestions.value = response.data?.data || []
    return projectQuestions.value
  }

  async function hideProjectQuestion(projectCode, questionId) {
    return api.patch(`/admin/projects/${encodeURIComponent(projectCode)}/questions/${questionId}/hide`)
  }

  async function publishEmergencyNotice(payload) {
    return api.post('/admin/emergency-notices', payload)
  }

  async function fetchOperationLogs() {
    const response = await api.get('/admin/operation-logs')
    operationLogs.value = response.data?.data || []
    return operationLogs.value
  }

  async function fetchSpecialRequests() {
    const response = await api.get('/admin/special-requests')
    specialRequests.value = response.data?.data || []
    return specialRequests.value
  }

  async function decideSpecialRequest(requestId, payload) {
    return api.post(`/admin/special-requests/${requestId}/decision`, payload)
  }

  async function exportFullProjectsCsv() {
    return api.get('/admin/exports/full-projects.csv', { responseType: 'blob' })
  }

  return {
    dashboard,
    operationLogs,
    specialRequests,
    qaProjects,
    projectQuestions,
    fetchDashboard,
    deleteAccount,
    initializeSecondRound,
    toggleBlindRecruiting,
    updateRecommendationPolicy,
    moderateQaPost,
    fetchQaProjects,
    fetchProjectQuestions,
    hideProjectQuestion,
    publishEmergencyNotice,
    fetchOperationLogs,
    fetchSpecialRequests,
    decideSpecialRequest,
    exportFullProjectsCsv
  }
}
