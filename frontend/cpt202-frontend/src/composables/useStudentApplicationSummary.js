import { ref } from 'vue'
import api from '@/lib/api'
import { createStudentFlowHelpers } from '@/composables/studentFlowShared'

export function useStudentApplicationSummary() {
  const summaryData = ref({})

  async function fetchApplicationSummary() {
    const response = await api.get('/flow/student/application-summary')
    summaryData.value = response.data?.data || {}
    return summaryData.value
  }

  return {
    summaryData,
    fetchApplicationSummary,
    ...createStudentFlowHelpers(summaryData)
  }
}
