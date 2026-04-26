import { ref } from 'vue'
import api from '@/lib/api'

export function useStudentMessages() {
  const messagesData = ref({})

  async function fetchMessages() {
    const response = await api.get('/flow/student/messages')
    messagesData.value = response.data?.data || {}
    return messagesData.value
  }

  return {
    messagesData,
    fetchMessages
  }
}
