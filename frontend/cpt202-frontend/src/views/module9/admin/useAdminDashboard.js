import { ref } from 'vue'
import api from '@/lib/api'

const dashboard = ref({})
const operationLogs = ref([])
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

  async function updateRecommendationPolicy(policy) {
    return api.post('/admin/recommendation-policy', { policy })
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

  async function unhideProjectQuestion(projectCode, questionId) {
    return api.patch(`/admin/projects/${encodeURIComponent(projectCode)}/questions/${questionId}/unhide`)
  }

  async function publishEmergencyNotice(payload) {
    return api.post('/admin/emergency-notices', payload)
  }

  async function fetchOperationLogs() {
    const response = await api.get('/admin/operation-logs')
    operationLogs.value = response.data?.data || []
    return operationLogs.value
  }

  async function exportFullProjectsCsv() {
    return api.get('/admin/exports/full-projects.csv', { responseType: 'blob' })
  }

  return {
    dashboard,
    operationLogs,
    qaProjects,
    projectQuestions,
    fetchDashboard,
    deleteAccount,
    initializeSecondRound,
    updateRecommendationPolicy,
    fetchQaProjects,
    fetchProjectQuestions,
    hideProjectQuestion,
    unhideProjectQuestion,
    publishEmergencyNotice,
    fetchOperationLogs,
    exportFullProjectsCsv
  }
}
