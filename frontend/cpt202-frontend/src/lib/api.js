import axios from 'axios'
import { getScopedStorageKey } from './frontendInstance'

const api = axios.create({
  baseURL: '/api'
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(getScopedStorageKey('user-token'))

  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }

  return config
})

export default api
