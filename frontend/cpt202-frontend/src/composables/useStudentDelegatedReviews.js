import { ref } from 'vue'
import api from '@/lib/api'

export function useStudentDelegatedReviews() {
  const delegatedReviewsData = ref({})

  async function fetchDelegatedReviews() {
    const response = await api.get('/flow/student/delegated-reviews')
    delegatedReviewsData.value = response.data?.data || {}
    return delegatedReviewsData.value
  }

  return {
    delegatedReviewsData,
    fetchDelegatedReviews
  }
}
