import { ref } from 'vue'
import api from '@/lib/api'
import { createStudentFlowHelpers } from '@/composables/studentFlowShared'

export function useStudentApplications() {
  const applicationsData = ref({})

  async function fetchApplications() {
    const response = await api.get('/flow/student/applications')
    applicationsData.value = response.data?.data || {}
    return applicationsData.value
  }

  return {
    applicationsData,
    fetchApplications,
    ...createStudentFlowHelpers(applicationsData)
  }
}
