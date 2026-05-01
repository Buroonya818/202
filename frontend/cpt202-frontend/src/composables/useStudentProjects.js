import { ref } from 'vue'
import api from '@/lib/api'
import { createStudentFlowHelpers } from '@/composables/studentFlowShared'

export function useStudentProjects(endpoint = '/browse-projects/student/projects') {
  const projectsData = ref({})

  async function fetchProjects(params = {}) {
    const response = await api.get(endpoint, { params })
    projectsData.value = response.data?.data || {}
    return projectsData.value
  }

  return {
    projectsData,
    fetchProjects,
    ...createStudentFlowHelpers(projectsData)
  }
}
