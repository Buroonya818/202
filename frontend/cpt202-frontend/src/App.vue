<template>
  <RouterView />
</template>

<script setup>
import { onMounted } from 'vue'
import { RouterView } from 'vue-router'
import api from '@/lib/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

onMounted(async () => {
  if (!userStore.token) return
  try {
    const response = await api.get('/auth/me')
    const info = response.data?.data
    if (response.data?.code === 200 && info) {
      userStore.setUserInfo(info)
    }
  } catch {
    // Let the global axios interceptor handle invalid sessions.
  }
})
</script>
