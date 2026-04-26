import { ref } from 'vue'
import api from '@/lib/api'
import { createStudentFlowHelpers } from '@/composables/studentFlowShared'

export function useStudentOverview() {
  const overview = ref({})

  async function fetchOverview() {
    const response = await api.get('/flow/student/overview')
    overview.value = response.data?.data || {}
    return overview.value
  }

  return {
    overview,
    fetchOverview,
    ...createStudentFlowHelpers(overview)
  }
}
