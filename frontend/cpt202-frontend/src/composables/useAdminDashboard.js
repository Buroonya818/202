import { ref } from 'vue'
import api from '@/lib/api'

const dashboard = ref({})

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

  return {
    dashboard,
    fetchDashboard,
    deleteAccount,
    initializeSecondRound,
    toggleBlindRecruiting,
    updateRecommendationPolicy,
    moderateQaPost
  }
}
