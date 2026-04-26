import { ref } from 'vue'
import api from '@/lib/api'
import { createStudentFlowHelpers } from '@/composables/studentFlowShared'

export function useStudentDashboard() {
  const dashboard = ref({})

  async function fetchDashboard(params = {}) {
    const response = await api.get('/flow/student/dashboard', { params })
    dashboard.value = response.data?.data || {}
    return dashboard.value
  }

  return {
    dashboard,
    fetchDashboard,
    ...createStudentFlowHelpers(dashboard)
  }
}
