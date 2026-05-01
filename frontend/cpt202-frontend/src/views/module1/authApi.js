import api from '@/lib/api'

export function login(payload) {
  return api.post('/auth/login', payload)
}

export function register(payload) {
  return api.post('/auth/register', payload)
}

export function fetchSecurityQuestions(loginId) {
  return api.get(`/auth/security-questions/${encodeURIComponent(loginId)}`)
}

export function resetPassword(payload) {
  return api.post('/auth/reset-password', payload)
}

export function fetchCurrentUser() {
  return api.get('/auth/me')
}

export function logout() {
  return api.post('/auth/logout')
}
